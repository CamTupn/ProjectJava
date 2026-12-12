package com.scentstation.service;

import com.scentstation.common.security.CurrentUserPrincipal;
import com.scentstation.common.security.CurrentUserService;
import com.scentstation.dto.request.TechnicalVerificationRequest;
import com.scentstation.entity.*;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.*;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/** REC07.1 foundation: append an attributed report; never settle physical or financial state. */
@Service
public class TechnicalVerificationService {
    private final DispenseCommandRepository commands;
    private final MachineRepository machines;
    private final MachineSlotRepository slots;
    private final OrderRepository orders;
    private final MaintenanceLogRepository logs;
    private final MaintenanceTicketRepository tickets;
    private final AuditLogService audit;
    private final CurrentUserService users;
    private final ObjectMapper json = new ObjectMapper();

    public TechnicalVerificationService(DispenseCommandRepository commands, MachineRepository machines,
            MachineSlotRepository slots, OrderRepository orders, MaintenanceLogRepository logs,
            MaintenanceTicketRepository tickets, AuditLogService audit, CurrentUserService users) {
        this.commands = commands; this.machines = machines; this.slots = slots; this.orders = orders;
        this.logs = logs; this.tickets = tickets; this.audit = audit; this.users = users;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AuditLog submit(Long commandId, TechnicalVerificationRequest request) {
        CurrentUserPrincipal actor = users.getCurrentUser();
        if (actor == null || actor.userId() == null || !actor.hasRole("TECHNICIAN") || actor.tenantId() == null) {
            throw new AccessDeniedException("Assigned technician required");
        }
        if (commandId == null || commandId <= 0 || request == null || request.maintenanceLogId() == null
                || request.maintenanceLogId() <= 0 || request.outcome() == null) {
            throw new IllegalArgumentException("Invalid technical verification request");
        }
        var candidate = commands.findReconciliationCandidate(commandId).orElseThrow(this::missing);
        Machine machine = machines.findByIdForUpdate(candidate.getMachineId()).orElseThrow(this::missing);
        if (!Objects.equals(actor.tenantId(), machine.getTenantId())) throw missing();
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
        if (command.getStatus() != DispenseCommandStatus.UNCERTAIN) throw conflict("Command is no longer uncertain");
        MaintenanceLog log = logs.findById(request.maintenanceLogId()).orElseThrow(this::missing);
        MaintenanceTicket ticket = tickets.findByIdAndTenantIdAndAssignedToUserId(log.getTicketId(), actor.tenantId(), actor.userId())
                .orElseThrow(this::missing);
        if (!Objects.equals(ticket.getMachineId(), machine.getId()) || !Objects.equals(log.getPerformedByUserId(), actor.userId())) throw missing();
        if (ticket.getStatus() == MaintenanceTicketStatus.CANCELLED || !"WORK_LOG".equals(log.getAction())
                || command.getCreatedAt() == null || log.getCreatedAt() == null || log.getCreatedAt().isBefore(command.getCreatedAt())) {
            throw conflict("Maintenance log is not eligible");
        }
        String description;
        try {
            var node = json.readTree(log.getDescription()).get("description");
            description = node != null && node.isTextual() ? node.asText() : "";
        } catch (Exception ex) { throw conflict("Maintenance log lacks a valid description"); }
        String marker = "[DISPENSE #" + commandId + "]";
        if (!description.startsWith(marker) || description.substring(marker.length()).trim().length() < 10) {
            throw conflict("Maintenance log must identify this command and describe the investigation");
        }
        validateVolume(command.getVolumeMl(), request);
        if (audit.technicalReportExists(machine.getTenantId(), commandId, log.getId())) {
            throw conflict("A verification report already exists for this maintenance log");
        }
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("commandStatus", command.getStatus().name());
        values.put("verificationOutcome", request.outcome().name());
        values.put("evidenceType", ReconciliationEvidenceType.MAINTENANCE_LOG.name());
        values.put("evidenceId", log.getId());
        if (request.actualVolumeMl() != null) values.put("actualVolumeMl", request.actualVolumeMl());
        return audit.record(AuditAction.SUBMIT_TECHNICAL_VERIFICATION, AuditAction.ENTITY_DISPENSE_COMMAND,
                commandId, machine.getTenantId(), actor.userId(), null, values);
    }

    static void validateVolume(BigDecimal requested, TechnicalVerificationRequest report) {
        BigDecimal actual = report.actualVolumeMl();
        if (requested == null || requested.signum() <= 0) throw conflict("Invalid requested volume");
        if (actual != null && (actual.signum() < 0 || actual.stripTrailingZeros().scale() > 2 || actual.compareTo(requested) > 0)) {
            throw conflict("Invalid reported volume");
        }
        boolean valid = switch (report.outcome()) {
            case SUCCESS -> actual != null && actual.compareTo(requested) == 0;
            case FAILED -> actual != null && actual.signum() == 0;
            case PARTIAL -> actual != null && actual.signum() > 0 && actual.compareTo(requested) < 0;
            case UNKNOWN -> actual == null;
        };
        if (!valid) throw conflict("Reported volume does not match verification outcome");
    }

    private ResourceNotFoundException missing() { return new ResourceNotFoundException("Verification resource not found"); }
    private static ResourceConflictException conflict(String message) { return new ResourceConflictException(message); }
}
