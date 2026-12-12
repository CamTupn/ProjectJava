package com.scentstation.service;

import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.common.security.CurrentUserService;
import com.scentstation.dto.request.DispenseReconciliationRequest;
import com.scentstation.dto.request.OrderReconciliationRequest;
import com.scentstation.entity.*;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Internal REC-04 service. Payment review is informational; no refund or dispatch is performed. */
@Service
public class OrderReconciliationService {
    private final OrderRepository orders;
    private final MachineRepository machines;
    private final MachineSlotRepository slots;
    private final DispenseCommandRepository commands;
    private final DispenseExecutionRepository executions;
    private final PaymentRepository payments;
    private final DispenseReconciliationService dispense;
    private final AuditLogService audit;
    private final CurrentUserService users;

    public OrderReconciliationService(OrderRepository orders, MachineRepository machines,
            MachineSlotRepository slots, DispenseCommandRepository commands,
            DispenseExecutionRepository executions, PaymentRepository payments,
            DispenseReconciliationService dispense, AuditLogService audit, CurrentUserService users) {
        this.orders = orders;
        this.machines = machines;
        this.slots = slots;
        this.commands = commands;
        this.executions = executions;
        this.payments = payments;
        this.dispense = dispense;
        this.audit = audit;
        this.users = users;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Result reconcile(Long orderId, OrderReconciliationRequest request) {
        CurrentUserPrincipal actor = users.getCurrentUser();
        if (actor == null || actor.userId() == null || !(actor.isPlatformSuperAdmin()
                || actor.hasRole("BRAND_ADMIN") || actor.hasRole("OPERATIONS_MANAGER"))) {
            throw new AccessDeniedException("Reconciliation requires a management role");
        }
        if (orderId == null || orderId <= 0 || request == null || request.reasonCode() == null
                || request.evidenceType() == null || request.evidenceId() == null || request.evidenceId() <= 0) {
            throw new IllegalArgumentException("Invalid reconciliation request");
        }
        var candidate = orders.findReconciliationCandidate(orderId).orElseThrow(this::notFound);
        if (!actor.isPlatformSuperAdmin() && (actor.tenantId() == null
                || !Objects.equals(actor.tenantId(), candidate.getTenantId()))) throw notFound();
        Machine machine = machines.findByIdForUpdate(candidate.getMachineId()).orElseThrow(this::notFound);
        MachineSlot slot = slots.findByIdForUpdate(candidate.getSlotId()).orElseThrow(this::notFound);
        Order order = orders.findByIdForUpdate(orderId).orElseThrow(this::notFound);
        if (!Objects.equals(order.getTenantId(), candidate.getTenantId())
                || !Objects.equals(machine.getTenantId(), order.getTenantId())
                || !Objects.equals(order.getMachineId(), machine.getId())
                || !Objects.equals(order.getSlotId(), slot.getId()) || slot.getMachine() == null
                || !Objects.equals(slot.getMachine().getId(), machine.getId())) throw conflict("Order scope is inconsistent");
        String before = order.getStatus();
        boolean refundRequested = request.reasonCode() == ReconciliationReason.MOCK_PAYMENT_REVIEW_CLOSED
                || request.reasonCode() == ReconciliationReason.MOCK_REFUND_VERIFIED_FAILURE;
        if (!Order.STATUS_REVIEW.equals(before) && !Order.STATUS_DISPENSED.equals(before)
                && !Order.STATUS_FAILED.equals(before)
                && !(refundRequested && Order.STATUS_REFUNDED.equals(before))) throw conflict("Order is not eligible for reconciliation");
        // PaymentService serializes callbacks on the order row. Never mutate payment here.
        List<Payment> ledger = payments.findByOrder_IdOrderByCreatedAtDesc(orderId);
        if (ledger.stream().anyMatch(p -> p.getOrder() == null || !Objects.equals(p.getOrder().getId(), orderId))) {
            throw conflict("Payment scope is inconsistent");
        }
        if (request.evidenceType() == ReconciliationEvidenceType.PAYMENT) {
            Payment p = ledger.stream().filter(x -> Objects.equals(x.getId(), request.evidenceId()))
                    .findFirst().orElseThrow(this::notFound);
            boolean mismatch = !matches(order, p);
            boolean late = p.getPaidAt() != null && order.getExpiresAt() != null
                    && !p.getPaidAt().isBefore(order.getExpiresAt());
            if (p.getStatus() != PaymentStatus.SUCCESS || !((request.reasonCode() == ReconciliationReason.PAYMENT_MISMATCH && mismatch)
                    || (request.reasonCode() == ReconciliationReason.LATE_PAYMENT && late)
                    || (request.reasonCode() == ReconciliationReason.DISPENSE_FAILURE_VERIFIED
                        && Order.STATUS_FAILED.equals(before)))) {
                throw conflict("Payment evidence does not establish the requested review reason");
            }
            return new Result(orderId, before, false, false, "PAYMENT_REVIEW_REQUIRED");
        }
        if (request.evidenceType() != ReconciliationEvidenceType.DISPENSE_EXECUTION) {
            throw conflict("Use verified terminal execution evidence or payment review evidence");
        }
        DispenseCommand command = commands.findByOrderIdForUpdate(orderId).orElseThrow(this::notFound);
        if (command.getCommandType() != DispenseCommandType.CUSTOMER_ORDER || command.getOrder() == null
                || !Objects.equals(command.getOrder().getId(), orderId) || command.getMachine() == null
                || !Objects.equals(command.getMachine().getId(), machine.getId()) || command.getSlot() == null
                || !Objects.equals(command.getSlot().getId(), slot.getId())) throw conflict("Command scope is inconsistent");
        DispenseExecution execution = executions.findByCommand_Id(command.getId()).orElseThrow(this::notFound);
        if (!Objects.equals(execution.getId(), request.evidenceId())) throw conflict("Execution evidence does not match order");
        boolean success = command.getStatus() == DispenseCommandStatus.SUCCESS
                && execution.getExecutionStatus() == DispenseExecutionStatus.SUCCESS;
        boolean failed = command.getStatus() == DispenseCommandStatus.FAILED
                && execution.getExecutionStatus() == DispenseExecutionStatus.FAILED;
        if (!success && !failed) throw conflict("Dispense outcome is not verified; reconcile the command first");
        if (refundRequested) {
            // Simulated refund only. The order row serializes callbacks and repeated requests.
            if (!(actor.isPlatformSuperAdmin() || actor.hasRole("BRAND_ADMIN") || actor.hasRole("OPERATIONS_MANAGER"))) {
                throw new AccessDeniedException("Mock payment closure requires a manager");
            }
            if (!failed || (!Order.STATUS_REVIEW.equals(before) && !Order.STATUS_FAILED.equals(before)
                    && !Order.STATUS_REFUNDED.equals(before))
                    || ledger.stream().anyMatch(p -> !"MOCK".equals(p.getProvider())
                        || p.getStatus() == PaymentStatus.PENDING)) {
                throw conflict("Only verified failed orders with settled mock payments are eligible");
            }
            List<Payment> successful = ledger.stream().filter(p -> p.getStatus() == PaymentStatus.SUCCESS
                    || p.getStatus() == PaymentStatus.REFUNDED).toList();
            if (successful.size() != 1 || !matches(order, successful.get(0))
                    || successful.get(0).getPaidAt() == null || order.getExpiresAt() == null
                    || !successful.get(0).getPaidAt().isBefore(order.getExpiresAt())) {
                throw conflict("Mock payment amount, timing or ledger requires separate review");
            }
            Payment payment = successful.get(0);
            if (Order.STATUS_REFUNDED.equals(before)) {
                if (payment.getStatus() != PaymentStatus.REFUNDED) throw conflict("Refunded order has inconsistent payment status");
                return new Result(orderId, before, false, false, "MOCK_REFUNDED");
            }
            if (payment.getStatus() == PaymentStatus.REFUNDED && !Order.STATUS_FAILED.equals(before)) {
                throw conflict("Refunded payment has inconsistent order status");
            }
            // Reuse terminal execution validation, including exact zero-volume evidence.
            dispense.reconcile(command.getId(), new DispenseReconciliationRequest(
                    DispenseReconciliationRequest.Outcome.FAILED, BigDecimal.ZERO,
                    ReconciliationReason.DISPENSE_FAILURE_VERIFIED, request.evidenceType(), request.evidenceId()));
            String paymentBefore = payment.getStatus().name();
            if (payment.getStatus() != PaymentStatus.REFUNDED) {
                payment.setStatus(PaymentStatus.REFUNDED);
                payments.saveAndFlush(payment);
            }
            order.setStatus(Order.STATUS_REFUNDED);
            orders.saveAndFlush(order);
            audit.record(AuditAction.RECONCILE_ORDER, "ORDER", orderId, order.getTenantId(), actor.userId(),
                    Map.of("orderStatus", before, "paymentStatus", paymentBefore),
                    Map.of("orderStatus", Order.STATUS_REFUNDED, "paymentStatus", "REFUNDED",
                            "reasonCode", ReconciliationReason.MOCK_REFUND_VERIFIED_FAILURE.name(),
                            "evidenceType", request.evidenceType().name(), "evidenceId", request.evidenceId(),
                            "paymentId", payment.getId(), "refundAmount", payment.getAmount(),
                            "currency", payment.getCurrency(), "provider", "MOCK"));
            return new Result(orderId, Order.STATUS_REFUNDED, true, false, "MOCK_REFUNDED");
        }
        if (success && request.reasonCode() != ReconciliationReason.DEVICE_RESULT_VERIFIED
                && request.reasonCode() != ReconciliationReason.INVENTORY_DISCREPANCY
                || failed && request.reasonCode() != ReconciliationReason.DISPENSE_FAILURE_VERIFIED) {
            throw conflict("Reason does not match execution outcome");
        }
        long paid = ledger.stream().filter(p -> p.getStatus() == PaymentStatus.SUCCESS).count();
        boolean pending = ledger.stream().anyMatch(p -> p.getStatus() == PaymentStatus.PENDING);
        if (failed && (paid > 0 || pending)) {
            // Keep REVIEW/FAILED as-is; never fabricate a refund or clear the financial exception.
            return new Result(orderId, before, false, false, "PAYMENT_REVIEW_REQUIRED");
        }
        if (success && (paid != 1 || pending || ledger.stream().anyMatch(p -> p.getStatus() == PaymentStatus.REFUNDED)
                || ledger.stream().filter(p -> p.getStatus() == PaymentStatus.SUCCESS).anyMatch(p -> !matches(order, p)
                    || p.getPaidAt() == null || order.getExpiresAt() != null && !p.getPaidAt().isBefore(order.getExpiresAt())))) {
            // Physical inventory can still be recovered through REC-03, independently of payment.
            throw conflict("Payment requires separate verification before closing the order");
        }
        String target = success ? Order.STATUS_DISPENSED : Order.STATUS_FAILED;
        if (!Order.STATUS_REVIEW.equals(before) && !target.equals(before)) throw conflict("Conflicting terminal order status");
        // Reuse REC-03: it verifies recorded volume and deduplicates inventory by execution ID.
        var result = dispense.reconcile(command.getId(), new DispenseReconciliationRequest(
                success ? DispenseReconciliationRequest.Outcome.SUCCESS : DispenseReconciliationRequest.Outcome.FAILED,
                success ? command.getVolumeMl() : BigDecimal.ZERO, request.reasonCode(),
                request.evidenceType(), request.evidenceId()));
        boolean changed = !before.equals(target);
        if (changed) {
            order.setStatus(target);
            orders.saveAndFlush(order);
        }
        if (changed || result.inventoryChanged()) {
            audit.record(AuditAction.RECONCILE_ORDER, "ORDER", orderId, order.getTenantId(), actor.userId(),
                    Map.of("orderStatus", before), Map.of("orderStatus", target,
                            "reasonCode", request.reasonCode().name(), "evidenceType", request.evidenceType().name(),
                            "evidenceId", request.evidenceId()));
        }
        return new Result(orderId, target, changed, result.inventoryChanged(), "RESOLVED");
    }

    private boolean matches(Order order, Payment payment) {
        return order.getUnitPrice() != null && payment.getAmount() != null
                && order.getUnitPrice().compareTo(payment.getAmount()) == 0 && order.getCurrency() != null
                && order.getCurrency().equalsIgnoreCase(payment.getCurrency());
    }
    private ResourceNotFoundException notFound() { return new ResourceNotFoundException("Reconciliation resource not found"); }
    private ResourceConflictException conflict(String message) { return new ResourceConflictException(message); }
    public record Result(Long orderId, String status, boolean orderChanged, boolean inventoryChanged, String disposition) { }
}
