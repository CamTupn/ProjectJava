package com.scentstation.service;

import com.scentstation.common.security.CurrentUserService;
import com.scentstation.dto.response.*;
import com.scentstation.entity.*;
import com.scentstation.repository.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/** Read-only context, not authorization to settle a command. Writes revalidate under lock. */
@Service
@Transactional(readOnly = true)
public class ReconciliationQueryService {
    private final OrderService orders;
    private final DispenseService dispense;
    private final DispenseCommandRepository commands;
    private final DispenseExecutionRepository executions;
    private final PaymentRepository payments;
    private final DeviceEventRepository events;
    private final CurrentUserService users;
    private final ObjectMapper json = new ObjectMapper();

    public ReconciliationQueryService(OrderService orders, DispenseService dispense,
            DispenseCommandRepository commands, DispenseExecutionRepository executions,
            PaymentRepository payments, DeviceEventRepository events, CurrentUserService users) {
        this.orders = orders; this.dispense = dispense; this.commands = commands;
        this.executions = executions; this.payments = payments; this.events = events; this.users = users;
    }

    private boolean management() {
        var actor = users.getCurrentUser();
        return actor.isPlatformSuperAdmin() || actor.hasRole("BRAND_ADMIN") || actor.hasRole("OPERATIONS_MANAGER");
    }

    public OrderContext order(Long id) {
        if (!management()) throw new AccessDeniedException("Management role required");
        requireId(id);
        OrderResponse order = orders.getOrder(id); // existing tenant-scoped lookup before any dependent query
        var command = commands.findByOrder_Id(id).map(c -> command(c.getId())).orElse(null);
        var ledger = payments.findByOrder_IdOrderByCreatedAtDesc(id).stream()
                .map(p -> new PaymentEvidence(p.getId(), p.getStatus().name(), p.getAmount(), p.getCurrency(), p.getProvider(), p.getPaidAt())).toList();
        return new OrderContext(order, command, ledger);
    }

    public CommandContext command(Long id) {
        if (!management() && !users.hasRole("TECHNICIAN")) throw new AccessDeniedException("Dispense read role required");
        requireId(id);
        DispenseCommand c = dispense.getCommand(id); // existing tenant check
        var execution = executions.findByCommand_Id(id).map(DispenseExecutionResponse::from).orElse(null);
        String prefix = "Command result [" + c.getCommandToken() + "]: ";
        var candidates = events.findReconciliationEvidence(c.getMachine().getId(), prefix + "SUCCESS", prefix + "FAILED", PageRequest.of(0, 50));
        List<DeviceEvidence> evidence = candidates.getContent().stream()
                .filter(e -> (prefix + "SUCCESS").equals(e.getMessage()) || (prefix + "FAILED").equals(e.getMessage()))
                .map(e -> new DeviceEvidence(e.getId(),
                (prefix + "SUCCESS").equals(e.getMessage()) ? "SUCCESS" : "FAILED", volume(e.getPayload()), e.getOccurredAt())).toList();
        return new CommandContext(DispenseCommandResponse.from(c), execution, evidence, candidates.hasNext());
    }

    private static void requireId(Long id) {
        if (id == null || id <= 0) throw new IllegalArgumentException("Invalid resource ID");
    }

    private BigDecimal volume(String payload) {
        if (payload == null) return null;
        try {
            var node = json.readTree(payload).get("volumeDispensedMl");
            return node != null && node.isNumber() && node.decimalValue().signum() >= 0 ? node.decimalValue() : null;
        } catch (Exception ex) { return null; }
    }

    public record OrderContext(OrderResponse order, CommandContext dispense, List<PaymentEvidence> payments,
            OrderIncidentClassifier.Incident incident) {
        public OrderContext(OrderResponse order, CommandContext dispense, List<PaymentEvidence> payments) {
            this(order, dispense, payments, OrderIncidentClassifier.classify(order, dispense, payments));
        }
    }
    public record CommandContext(DispenseCommandResponse command, DispenseExecutionResponse execution,
            List<DeviceEvidence> deviceEvidence, boolean moreDeviceEvidence) {}
    public record DeviceEvidence(Long id, String outcome, BigDecimal actualVolumeMl, LocalDateTime occurredAt) {}
    public record PaymentEvidence(Long id, String status, BigDecimal amount, String currency, String provider, LocalDateTime paidAt) {}
}
