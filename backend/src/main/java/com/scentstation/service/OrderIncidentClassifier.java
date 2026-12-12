package com.scentstation.service;

import com.scentstation.dto.response.OrderResponse;
import com.scentstation.service.ReconciliationQueryService.CommandContext;
import com.scentstation.service.ReconciliationQueryService.PaymentEvidence;
import java.math.BigDecimal;
import java.util.List;

/** Conservative read-only classification. Never infers a physical outcome from a missing row. */
public final class OrderIncidentClassifier {
    private OrderIncidentClassifier() {}
    public enum Code { NOT_IN_REVIEW, PAYMENT_UNVERIFIED, PAYMENT_MISMATCH, LATE_PAYMENT,
        NO_COMMAND, COMMAND_CANCELLED, COMMAND_IN_PROGRESS, DEVICE_RESULT_UNKNOWN,
        EVIDENCE_INCONSISTENT, VERIFIED_FAILURE, VERIFIED_SUCCESS }
    public enum Team { NONE, PAYMENT, OPERATIONS, SYSTEM, DEVICE }
    public record Incident(Code code, Team team, boolean canSynchronize, Long executionId) {}
    private static Incident issue(Code code, Team team) { return new Incident(code, team, false, null); }

    public static Incident classify(OrderResponse order, CommandContext context, List<PaymentEvidence> ledger) {
        boolean failedOrder = "FAILED".equals(order.status());
        if (!"REVIEW".equals(order.status()) && !failedOrder) return issue(Code.NOT_IN_REVIEW, Team.NONE);
        if (failedOrder && ledger.stream().noneMatch(p -> "SUCCESS".equals(p.status()))) return issue(Code.NOT_IN_REVIEW, Team.NONE);
        var paid = ledger.stream().filter(p -> "SUCCESS".equals(p.status())).toList();
        if (paid.size() != 1 || ledger.stream().anyMatch(p -> "PENDING".equals(p.status()) || "REFUNDED".equals(p.status())))
            return issue(Code.PAYMENT_UNVERIFIED, Team.PAYMENT);
        var p = paid.get(0);
        if (p.amount() == null || order.unitPrice() == null || p.amount().compareTo(order.unitPrice()) != 0
                || order.currency() == null || !order.currency().equalsIgnoreCase(p.currency()))
            return issue(Code.PAYMENT_MISMATCH, Team.PAYMENT);
        if (p.paidAt() == null || order.expiresAt() == null) return issue(Code.PAYMENT_UNVERIFIED, Team.PAYMENT);
        if (!p.paidAt().isBefore(order.expiresAt())) return issue(Code.LATE_PAYMENT, Team.PAYMENT);
        if (context == null) return issue(Code.NO_COMMAND, Team.OPERATIONS);
        var c = context.command();
        var e = context.execution();
        if (!java.util.Objects.equals(c.orderId(), order.id()) || !java.util.Objects.equals(c.machineId(), order.machineId())
                || !java.util.Objects.equals(c.slotId(), order.slotId()) || !"CUSTOMER_ORDER".equals(c.commandType()))
            return issue(Code.EVIDENCE_INCONSISTENT, Team.SYSTEM);
        if ("CANCELLED".equals(c.status())) return issue(Code.COMMAND_CANCELLED, Team.OPERATIONS);
        if ("UNCERTAIN".equals(c.status())) return issue(Code.DEVICE_RESULT_UNKNOWN, Team.DEVICE);
        if (List.of("PENDING", "SENT", "ACKNOWLEDGED").contains(c.status())) return issue(Code.COMMAND_IN_PROGRESS, Team.SYSTEM);
        boolean success = "SUCCESS".equals(c.status());
        if ((!success && !"FAILED".equals(c.status())) || e == null || !c.status().equals(e.executionStatus())
                || !java.util.Objects.equals(e.commandId(), c.id()) || e.id() == null || c.volumeMl() == null || c.volumeMl().signum() <= 0)
            return issue(Code.EVIDENCE_INCONSISTENT, Team.SYSTEM);
        BigDecimal expected = success ? c.volumeMl() : BigDecimal.ZERO;
        if (e.volumeDispensedMl() == null || e.volumeDispensedMl().compareTo(expected) != 0 || context.moreDeviceEvidence()
                || context.deviceEvidence().stream().anyMatch(d -> !c.status().equals(d.outcome())
                    || d.actualVolumeMl() == null || d.actualVolumeMl().compareTo(expected) != 0))
            return issue(Code.EVIDENCE_INCONSISTENT, Team.SYSTEM);
        if (failedOrder && success) return issue(Code.EVIDENCE_INCONSISTENT, Team.SYSTEM);
        return success ? new Incident(Code.VERIFIED_SUCCESS, Team.SYSTEM, true, e.id())
                : issue(Code.VERIFIED_FAILURE, Team.PAYMENT);
    }
}
