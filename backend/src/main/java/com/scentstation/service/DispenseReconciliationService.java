package com.scentstation.service;

import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.common.security.CurrentUserService;
import com.scentstation.contract.InventoryPort;
import com.scentstation.dto.request.DispenseReconciliationRequest;
import com.scentstation.entity.*;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Internal service. No public endpoint until REC-05. */
@Service
public class DispenseReconciliationService {
    private final DispenseCommandRepository commands;
    private final DispenseExecutionRepository executions;
    private final MachineRepository machines;
    private final MachineSlotRepository slots;
    private final OrderRepository orders;
    private final DeviceEventRepository events;
    private final InventoryPort inventory;
    private final AuditLogService audit;
    private final CurrentUserService users;
    private final ObjectMapper json = new ObjectMapper();

    public DispenseReconciliationService(DispenseCommandRepository commands,
            DispenseExecutionRepository executions, MachineRepository machines,
            MachineSlotRepository slots, OrderRepository orders, DeviceEventRepository events,
            InventoryPort inventory, AuditLogService audit, CurrentUserService users) {
        this.commands = commands;
        this.executions = executions;
        this.machines = machines;
        this.slots = slots;
        this.orders = orders;
        this.events = events;
        this.inventory = inventory;
        this.audit = audit;
        this.users = users;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Result reconcile(Long id, DispenseReconciliationRequest request) {
        return reconcileInternal(id, request, false);
    }

    // Only the approval service may call this internal path, inside its transaction.
    // The public reconciliation endpoint never accepts a technical report as evidence.
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    Result reconcileApprovedTechnical(Long id, DispenseReconciliationRequest request) {
        return reconcileInternal(id, request, true);
    }

    private Result reconcileInternal(Long id, DispenseReconciliationRequest request, boolean approvedTechnical) {
        CurrentUserPrincipal actor = users.getCurrentUser();
        if (actor == null || actor.userId() == null || !(actor.isPlatformSuperAdmin()
                || actor.hasRole("BRAND_ADMIN") || actor.hasRole("OPERATIONS_MANAGER"))) {
            throw new AccessDeniedException("Reconciliation requires a management role");
        }
        validateInput(id, request, approvedTechnical);
        // Match the dispatch lock order. MQTT result processing locks the same command.
        var candidate = commands.findReconciliationCandidate(id).orElseThrow(this::notFound);
        Machine machine = machines.findByIdForUpdate(candidate.getMachineId()).orElseThrow(this::notFound);
        if (!actor.isPlatformSuperAdmin() && (actor.tenantId() == null
                || !Objects.equals(actor.tenantId(), machine.getTenantId()))) throw notFound();
        MachineSlot slot = slots.findByIdForUpdate(candidate.getSlotId()).orElseThrow(this::notFound);
        Order order = candidate.getOrderId() == null ? null : orders.findByIdForUpdate(candidate.getOrderId())
                .orElseThrow(this::notFound);
        DispenseCommand command = commands.findByIdForUpdate(id).orElseThrow(this::notFound);
        if (!Objects.equals(command.getMachine().getId(), machine.getId())
                || !Objects.equals(command.getSlot().getId(), slot.getId())
                || !Objects.equals(slot.getMachine().getId(), machine.getId())
                || !Objects.equals(command.getOrder() == null ? null : command.getOrder().getId(), candidate.getOrderId())
                || (order != null && (!Objects.equals(order.getTenantId(), machine.getTenantId())
                    || !Objects.equals(order.getMachineId(), machine.getId())
                    || !Objects.equals(order.getSlotId(), slot.getId())))) {
            throw conflict("Command scope changed or is inconsistent");
        }
        if (commands.isSlotRecoveryRecorded(id, machine.getTenantId())) {
            throw conflict("Slot was recovered against a verified stock baseline; historical outcome requires separate manual review");
        }
        // The existing inventory model supports exact full-volume success or zero-volume failure only.
        boolean success = request.outcome() == DispenseReconciliationRequest.Outcome.SUCCESS;
        BigDecimal volume = request.actualVolumeMl();
        if (command.getVolumeMl() == null || command.getVolumeMl().signum() <= 0
                || (success ? volume.compareTo(command.getVolumeMl()) != 0 : volume.signum() != 0)) {
            throw conflict("Partial or mismatched volume requires further investigation");
        }
        DispenseCommandStatus target = success ? DispenseCommandStatus.SUCCESS : DispenseCommandStatus.FAILED;
        DispenseExecutionStatus executionTarget = success ? DispenseExecutionStatus.SUCCESS : DispenseExecutionStatus.FAILED;
        DispenseCommandStatus before = command.getStatus();
        if (before != DispenseCommandStatus.UNCERTAIN && before != target) {
            throw conflict("Only uncertain commands or matching terminal results can be reconciled");
        }
        DispenseExecution execution = executions.findByCommand_Id(id).orElse(null);
        if (execution != null && execution.getExecutionStatus() != DispenseExecutionStatus.UNCERTAIN
                && execution.getExecutionStatus() != executionTarget) throw conflict("Conflicting execution result");
        if (before == target && (execution == null || execution.getExecutionStatus() != executionTarget)) {
            throw conflict("Terminal command has inconsistent execution");
        }
        if (approvedTechnical) {
            if (before != DispenseCommandStatus.UNCERTAIN
                    || (execution != null && execution.getExecutionStatus() != DispenseExecutionStatus.UNCERTAIN)) {
                throw conflict("Technical report is stale; use the recorded device result");
            }
        } else {
            verifyEvidence(command, execution, request, executionTarget);
        }
        String orderTarget = success ? Order.STATUS_DISPENSED : Order.STATUS_FAILED;
        if (command.getCommandType() == DispenseCommandType.CUSTOMER_ORDER && order == null
                || command.getCommandType() == DispenseCommandType.DIAGNOSTIC && order != null) {
            throw conflict("Command type and order do not match");
        }
        if (order != null && !Order.STATUS_REVIEW.equals(order.getStatus())
                && !Order.STATUS_DISPENSING.equals(order.getStatus())
                && !Order.STATUS_PAID.equals(order.getStatus())
                && !orderTarget.equals(order.getStatus())) throw conflict("Order is not eligible for reconciliation");
        if (success && order != null && (slot.getProduct() == null
                || !Objects.equals(slot.getProduct().getId(), order.getProductId())
                || !Objects.equals(slot.getProduct().getTenantId(), machine.getTenantId()))) {
            throw conflict("Slot product no longer matches the order");
        }
        Map<String, Object> oldValues = new HashMap<>();
        oldValues.put("commandStatus", before.name());
        if (execution != null) oldValues.put("executionStatus", execution.getExecutionStatus().name());
        boolean changed = before != target;
        if (changed) {
            if (execution == null) {
                execution = new DispenseExecution();
                execution.setCommand(command);
                execution.setRecordedAt(LocalDateTime.now(ZoneOffset.UTC));
            }
            execution.setExecutionStatus(executionTarget);
            execution.setErrorCode(success ? null : "RECONCILED_FAILURE");
            execution.setHardwareTelemetry("{\"volumeDispensedMl\":" + volume.toPlainString()
                    + (approvedTechnical ? ",\"source\":\"APPROVED_TECHNICAL_VERIFICATION\",\"verificationId\":" + request.evidenceId() : "")
                    + "}");
            command.setStatus(target);
            command.setCompletedAt(LocalDateTime.now(ZoneOffset.UTC));
            commands.saveAndFlush(command);
            execution = executions.saveAndFlush(execution);
        }
        // InventoryPort checks the execution ID under a slot lock; duplicate deductions are no-ops.
        boolean stockChanged = success && inventory.recordSuccessfulDispense(execution.getId()).isPresent();
        // Physical reconciliation does not settle a financial exception. REC-04 closes the order.
        boolean orderChanged = order != null && (Order.STATUS_PAID.equals(order.getStatus())
                || Order.STATUS_DISPENSING.equals(order.getStatus()));
        if (orderChanged) {
            order.setStatus(Order.STATUS_REVIEW);
            orders.saveAndFlush(order);
        }
        if (changed || stockChanged || orderChanged) {
            audit.record(AuditAction.RECONCILE_DISPENSE, "DISPENSE_COMMAND", id, machine.getTenantId(),
                    actor.userId(), oldValues, Map.of("commandStatus", target.name(),
                            "executionStatus", executionTarget.name(), "actualVolumeMl", volume,
                            "reasonCode", request.reasonCode().name(), "evidenceType", request.evidenceType().name(),
                            "evidenceId", request.evidenceId(), "executionId", execution.getId()));
        }
        return new Result(id, execution.getId(), target.name(), stockChanged,
                inventory.hasUnreconciledCommands(slot.getId()));
    }

    private void verifyEvidence(DispenseCommand command, DispenseExecution execution,
            DispenseReconciliationRequest request, DispenseExecutionStatus expected) {
        String payload;
        if (request.evidenceType() == ReconciliationEvidenceType.DISPENSE_EXECUTION) {
            if (execution == null || !Objects.equals(execution.getId(), request.evidenceId())
                    || execution.getExecutionStatus() != expected) throw conflict("Execution evidence does not match");
            payload = execution.getHardwareTelemetry();
        } else if (request.evidenceType() == ReconciliationEvidenceType.DEVICE_EVENT) {
            DeviceEvent event = events.findById(request.evidenceId()).orElseThrow(this::notFound);
            if (!Objects.equals(event.getMachine().getId(), command.getMachine().getId())
                    || !"RESULT".equals(event.getEventType())
                    || !("Command result [" + command.getCommandToken() + "]: " + expected.name()).equals(event.getMessage())) {
                throw conflict("Device event does not establish this command outcome");
            }
            payload = event.getPayload();
        } else {
            throw conflict("Only verified device results or matching execution evidence are supported");
        }
        if (payload == null) throw conflict("Evidence lacks recorded volume");
        BigDecimal verified;
        try {
            JsonNode node = json.readTree(payload).get("volumeDispensedMl");
            if (node == null || !node.isNumber()) throw new IllegalArgumentException("Missing volume");
            verified = node.decimalValue();
        } catch (Exception ex) {
            throw conflict("Evidence lacks a valid recorded volume");
        }
        if (verified.compareTo(request.actualVolumeMl()) != 0) throw conflict("Evidence volume does not match");
    }

    private void validateInput(Long id, DispenseReconciliationRequest r, boolean approvedTechnical) {
        if (id == null || id <= 0 || r == null || r.outcome() == null || r.actualVolumeMl() == null
                || r.actualVolumeMl().signum() < 0 || r.reasonCode() == null || r.evidenceType() == null
                || r.evidenceId() == null || r.evidenceId() <= 0) throw new IllegalArgumentException("Invalid reconciliation request");
        if (approvedTechnical) {
            if (r.reasonCode() != ReconciliationReason.TECHNICAL_VERIFICATION_APPROVED
                    || r.evidenceType() != ReconciliationEvidenceType.TECHNICAL_VERIFICATION) {
                throw conflict("Approved technical report required");
            }
            return;
        }
        if (r.evidenceType() == ReconciliationEvidenceType.TECHNICAL_VERIFICATION) {
            throw conflict("Technical reports require separate approval");
        }
        if (r.reasonCode() != ReconciliationReason.DEVICE_RESULT_VERIFIED
                && r.reasonCode() != ReconciliationReason.INVENTORY_DISCREPANCY
                && r.reasonCode() != ReconciliationReason.DISPENSE_FAILURE_VERIFIED) {
            throw conflict("Reason is not applicable to dispense reconciliation");
        }
    }

    private ResourceNotFoundException notFound() { return new ResourceNotFoundException("Reconciliation resource not found"); }
    private ResourceConflictException conflict(String message) { return new ResourceConflictException(message); }

    public record Result(Long commandId, Long executionId, String status,
            boolean inventoryChanged, boolean slotHasUnreconciledCommands) { }
}
