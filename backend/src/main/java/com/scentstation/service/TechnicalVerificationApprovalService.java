package com.scentstation.service;

import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.common.security.CurrentUserService;
import com.scentstation.dto.request.DispenseReconciliationRequest;
import com.scentstation.dto.request.TechnicalVerificationDecisionRequest;
import com.scentstation.dto.request.TechnicalVerificationRequest;
import com.scentstation.entity.*;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.*;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Internal approval workflow. All physical changes and the decision commit atomically. */
@Service
public class TechnicalVerificationApprovalService {
    private static final List<String> DECISIONS = List.of(
            AuditAction.APPROVE_TECHNICAL_VERIFICATION.name(), AuditAction.REJECT_TECHNICAL_VERIFICATION.name());
    private final DispenseCommandRepository commands;
    private final MachineRepository machines;
    private final MachineSlotRepository slots;
    private final OrderRepository orders;
    private final AuditLogRepository records;
    private final MaintenanceLogRepository logs;
    private final MaintenanceTicketRepository tickets;
    private final DeviceEventRepository events;
    private final DispenseReconciliationService dispense;
    private final AuditLogService audit;
    private final CurrentUserService users;
    @org.springframework.beans.factory.annotation.Autowired
    private PaymentRepository payments;
    @org.springframework.beans.factory.annotation.Autowired
    private DispenseExecutionRepository executions;
    private final ObjectMapper json = new ObjectMapper();

    public TechnicalVerificationApprovalService(DispenseCommandRepository commands, MachineRepository machines,
            MachineSlotRepository slots, OrderRepository orders, AuditLogRepository records,
            MaintenanceLogRepository logs, MaintenanceTicketRepository tickets, DeviceEventRepository events,
            DispenseReconciliationService dispense, AuditLogService audit, CurrentUserService users) {
        this.commands = commands; this.machines = machines; this.slots = slots; this.orders = orders;
        this.records = records; this.logs = logs; this.tickets = tickets; this.events = events;
        this.dispense = dispense; this.audit = audit; this.users = users;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Result decide(Long commandId, Long reportId, TechnicalVerificationDecisionRequest request) {
        CurrentUserPrincipal actor = users.getCurrentUser();
        if (actor == null || actor.userId() == null || !(actor.isPlatformSuperAdmin()
                || actor.hasRole("BRAND_ADMIN") || actor.hasRole("OPERATIONS_MANAGER"))) {
            throw new AccessDeniedException("Management role required for verification decision");
        }
        if (commandId == null || commandId <= 0 || reportId == null || reportId <= 0 || request == null
                || request.decision() == null || ((request.decision() == TechnicalVerificationDecisionRequest.Decision.REJECT)
                    != (request.rejectionReason() != null))) {
            throw new IllegalArgumentException("Invalid verification decision");
        }
        var candidate = commands.findReconciliationCandidate(commandId).orElseThrow(this::missing);
        Machine machine = machines.findByIdForUpdate(candidate.getMachineId()).orElseThrow(this::missing);
        if (!actor.isPlatformSuperAdmin() && (actor.tenantId() == null
                || !Objects.equals(actor.tenantId(), machine.getTenantId()))) throw missing();
        MachineSlot slot = slots.findByIdForUpdate(candidate.getSlotId()).orElseThrow(this::missing);
        Order order = candidate.getOrderId() == null ? null : orders.findByIdForUpdate(candidate.getOrderId()).orElseThrow(this::missing);
        DispenseCommand command = commands.findByIdForUpdate(commandId).orElseThrow(this::missing);
        if (!Objects.equals(command.getMachine().getId(), machine.getId())
                || !Objects.equals(command.getSlot().getId(), slot.getId())
                || !Objects.equals(slot.getMachine().getId(), machine.getId())
                || !Objects.equals(command.getOrder() == null ? null : command.getOrder().getId(), candidate.getOrderId())
                || (order != null && (!Objects.equals(order.getTenantId(), machine.getTenantId())
                    || !Objects.equals(order.getMachineId(), machine.getId()) || !Objects.equals(order.getSlotId(), slot.getId())))) {
            throw conflict("Command scope changed or is inconsistent");
        }
        AuditLog report = records.findById(reportId).orElseThrow(this::missing);
        if (!AuditAction.SUBMIT_TECHNICAL_VERIFICATION.name().equals(report.getAction())
                || !AuditAction.ENTITY_DISPENSE_COMMAND.equals(report.getEntityType())
                || !Objects.equals(report.getEntityId(), commandId)
                || !Objects.equals(report.getTenantId(), machine.getTenantId()) || report.getUserId() == null) throw missing();
        if (Objects.equals(report.getUserId(), actor.userId())) throw new AccessDeniedException("Cannot decide your own verification report");
        // The command lock serializes all decisions, including rejects, for the same report.
        if (records.existsByTenantIdAndEntityTypeAndEntityIdAndActionIn(machine.getTenantId(),
                AuditAction.ENTITY_TECHNICAL_VERIFICATION, reportId, DECISIONS)) throw conflict("Verification report already decided");
        if (command.getStatus() != DispenseCommandStatus.UNCERTAIN) throw conflict("Command is no longer uncertain");
        TechnicalVerificationRequest submitted = readReport(report);
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("commandId", commandId);
        values.put("technicianId", report.getUserId());
        values.put("verificationOutcome", submitted.outcome().name());
        values.put("evidenceId", submitted.maintenanceLogId());
        if (request.decision() == TechnicalVerificationDecisionRequest.Decision.REJECT) {
            values.put("commandStatus", command.getStatus().name());
            values.put("decisionReason", request.rejectionReason().name());
            AuditLog decision = audit.record(AuditAction.REJECT_TECHNICAL_VERIFICATION,
                    AuditAction.ENTITY_TECHNICAL_VERIFICATION, reportId, machine.getTenantId(), actor.userId(), null, values);
            return new Result(reportId, decision.getId(), "REJECTED", command.getStatus().name(), null, false);
        }
        if (submitted.outcome() == TechnicalVerificationRequest.Outcome.UNKNOWN) {
            // Financial goodwill closure only, never a verified physical result.
            if (!actor.hasRole("OPERATIONS_MANAGER") && !actor.isPlatformSuperAdmin())
                throw new AccessDeniedException("Operations must approve unknown-result refunds");
            if (order == null || command.getCommandType() != DispenseCommandType.CUSTOMER_ORDER
                    || !Order.STATUS_REVIEW.equals(order.getStatus())
                    || !commands.isSlotRecoveryRecorded(commandId, machine.getTenantId()))
                throw conflict("Recover the uncertain slot safely before refunding an unknown result");
            TechnicalVerificationService.validateVolume(command.getVolumeMl(), submitted);
            verifyMaintenanceLog(command, machine, report, submitted);
            if (!"ONLINE".equals(machine.getConnectionStatus()) || !"MAINTENANCE".equals(machine.getOperationalStatus()))
                throw conflict("Machine must remain online and in maintenance until settlement");
            String prefix = "Command result [" + command.getCommandToken() + "]: ";
            if (events.findReconciliationEvidence(machine.getId(), prefix + "SUCCESS", prefix + "FAILED", PageRequest.of(0, 1)).hasContent()
                    || executions.findByCommand_Id(commandId).filter(e -> e.getExecutionStatus() != DispenseExecutionStatus.UNCERTAIN).isPresent())
                throw conflict("A terminal device result exists; investigate instead of goodwill refund");
            var ledger = payments.findByOrder_IdOrderByCreatedAtDesc(order.getId());
            if (ledger.stream().anyMatch(p -> p.getOrder() == null || !Objects.equals(p.getOrder().getId(), order.getId())
                    || !"MOCK".equals(p.getProvider()) || p.getStatus() == PaymentStatus.PENDING || p.getStatus() == PaymentStatus.REFUNDED))
                throw conflict("Only settled mock payments are eligible");
            var paid = ledger.stream().filter(p -> p.getStatus() == PaymentStatus.SUCCESS).toList();
            if (paid.size() != 1) throw conflict("Exactly one successful mock payment required");
            Payment payment = paid.get(0);
            if (payment.getAmount() == null || order.getUnitPrice() == null || payment.getAmount().signum() <= 0
                    || payment.getAmount().compareTo(order.getUnitPrice()) != 0 || order.getCurrency() == null
                    || !order.getCurrency().equalsIgnoreCase(payment.getCurrency()) || payment.getPaidAt() == null
                    || order.getExpiresAt() == null || !payment.getPaidAt().isBefore(order.getExpiresAt()))
                throw conflict("Payment amount, currency or timing requires separate review");
            payment.setStatus(PaymentStatus.REFUNDED);
            payments.saveAndFlush(payment);
            order.setStatus(Order.STATUS_REFUNDED);
            orders.saveAndFlush(order);
            audit.record(AuditAction.RECONCILE_ORDER, "ORDER", order.getId(), machine.getTenantId(), actor.userId(),
                    Map.of("orderStatus", "REVIEW", "paymentStatus", "SUCCESS"),
                    Map.of("orderStatus", "REFUNDED", "paymentStatus", "REFUNDED", "reasonCode", "MOCK_REFUND_UNKNOWN_OUTCOME",
                            "evidenceType", "TECHNICAL_VERIFICATION", "evidenceId", reportId, "paymentId", payment.getId(),
                            "refundAmount", payment.getAmount(), "currency", payment.getCurrency(), "provider", "MOCK"));
            values.put("commandStatus", "UNCERTAIN");
            values.put("financialDisposition", "MOCK_REFUND_UNKNOWN_OUTCOME");
            AuditLog decision = audit.record(AuditAction.APPROVE_TECHNICAL_VERIFICATION,
                    AuditAction.ENTITY_TECHNICAL_VERIFICATION, reportId, machine.getTenantId(), actor.userId(), null, values);
            return new Result(reportId, decision.getId(), "APPROVED", "UNCERTAIN", null, false);
        }
        if (submitted.outcome() != TechnicalVerificationRequest.Outcome.SUCCESS
                && submitted.outcome() != TechnicalVerificationRequest.Outcome.FAILED) {
            throw conflict("Partial or unknown results cannot be approved for settlement");
        }
        TechnicalVerificationService.validateVolume(command.getVolumeMl(), submitted);
        verifyMaintenanceLog(command, machine, report, submitted);
        // Prefer recorded device results over human attestations. An existing result must be investigated via REC-03.
        String prefix = "Command result [" + command.getCommandToken() + "]: ";
        if (events.findReconciliationEvidence(machine.getId(), prefix + "SUCCESS", prefix + "FAILED", PageRequest.of(0, 1)).hasContent()) {
            throw conflict("Device result exists; reconcile using device evidence instead");
        }
        var outcome = DispenseReconciliationRequest.Outcome.valueOf(submitted.outcome().name());
        var settled = dispense.reconcileApprovedTechnical(commandId, new DispenseReconciliationRequest(outcome,
                submitted.actualVolumeMl(), ReconciliationReason.TECHNICAL_VERIFICATION_APPROVED,
                ReconciliationEvidenceType.TECHNICAL_VERIFICATION, reportId));
        values.put("commandStatus", settled.status());
        values.put("executionId", settled.executionId());
        values.put("actualVolumeMl", submitted.actualVolumeMl());
        AuditLog decision = audit.record(AuditAction.APPROVE_TECHNICAL_VERIFICATION,
                AuditAction.ENTITY_TECHNICAL_VERIFICATION, reportId, machine.getTenantId(), actor.userId(), null, values);
        return new Result(reportId, decision.getId(), "APPROVED", settled.status(), settled.executionId(), settled.inventoryChanged());
    }

    private TechnicalVerificationRequest readReport(AuditLog report) {
        try {
            var node = json.readTree(report.getNewValues());
            if (!"UNCERTAIN".equals(node.path("commandStatus").asText())
                    || !"MAINTENANCE_LOG".equals(node.path("evidenceType").asText())
                    || !node.path("evidenceId").isIntegralNumber() || !node.path("evidenceId").canConvertToLong()) throw conflict("Invalid stored verification");
            long logId = node.path("evidenceId").longValue();
            if (logId <= 0) throw conflict("Invalid stored verification");
            var outcome = TechnicalVerificationRequest.Outcome.valueOf(node.path("verificationOutcome").asText());
            var actual = node.get("actualVolumeMl");
            if (actual != null && !actual.isNull() && !actual.isNumber()) throw conflict("Invalid stored volume");
            BigDecimal volume = actual == null || actual.isNull() ? null : actual.decimalValue();
            return new TechnicalVerificationRequest(logId, outcome, volume);
        } catch (Exception ex) {
            throw conflict("Stored verification report is invalid");
        }
    }

    private void verifyMaintenanceLog(DispenseCommand command, Machine machine, AuditLog report, TechnicalVerificationRequest submitted) {
        MaintenanceLog log = logs.findById(submitted.maintenanceLogId()).orElseThrow(this::missing);
        // Read only: maintenance updates lock the ticket first; taking a new ticket lock here
        // would expand the lock graph. Revalidate current assignment/status before settlement.
        MaintenanceTicket ticket = tickets.findByIdAndTenantIdAndAssignedToUserId(log.getTicketId(), machine.getTenantId(), report.getUserId())
                .orElseThrow(this::missing);
        if (!Objects.equals(ticket.getMachineId(), machine.getId()) || !Objects.equals(log.getPerformedByUserId(), report.getUserId())) throw missing();
        if (ticket.getStatus() == MaintenanceTicketStatus.CANCELLED || !"WORK_LOG".equals(log.getAction())
                || command.getCreatedAt() == null || log.getCreatedAt() == null || report.getCreatedAt() == null
                || log.getCreatedAt().isBefore(command.getCreatedAt()) || log.getCreatedAt().isAfter(report.getCreatedAt())) {
            throw conflict("Maintenance log is no longer eligible");
        }
        try {
            var description = json.readTree(log.getDescription()).get("description");
            String marker = "[DISPENSE #" + command.getId() + "]";
            if (description == null || !description.isTextual() || !description.asText().startsWith(marker)
                    || description.asText().substring(marker.length()).trim().length() < 10) {
                throw conflict("Maintenance log does not identify this command");
            }
        } catch (Exception ex) { throw conflict("Maintenance log does not identify this command"); }
    }

    private ResourceNotFoundException missing() { return new ResourceNotFoundException("Verification resource not found"); }
    private static ResourceConflictException conflict(String message) { return new ResourceConflictException(message); }

    public record Result(Long reportId, Long decisionAuditId, String decision, String commandStatus,
                         Long executionId, boolean inventoryChanged) { }
}
