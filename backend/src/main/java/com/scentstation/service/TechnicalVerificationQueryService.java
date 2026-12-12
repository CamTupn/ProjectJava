package com.scentstation.service;

import com.scentstation.common.security.CurrentUserService;
import com.scentstation.entity.*;
import com.scentstation.exception.ResourceConflictException;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TechnicalVerificationQueryService {
    private final DispenseService dispense;
    private final AuditLogRepository records;
    private final MaintenanceLogRepository logs;
    private final MaintenanceTicketRepository tickets;
    private final CurrentUserService users;
    private final UserRepository userRepository;
    private final ObjectMapper json = new ObjectMapper();
    private static final List<String> DECISIONS = List.of(AuditAction.APPROVE_TECHNICAL_VERIFICATION.name(),
            AuditAction.REJECT_TECHNICAL_VERIFICATION.name());

    public TechnicalVerificationQueryService(DispenseService dispense, AuditLogRepository records,
            MaintenanceLogRepository logs, MaintenanceTicketRepository tickets, CurrentUserService users, UserRepository userRepository) {
        this.dispense = dispense; this.records = records; this.logs = logs; this.tickets = tickets; this.users = users; this.userRepository = userRepository;
    }

    public Page<ReportView> list(Long commandId, int page, int size) {
        var actor = users.getCurrentUser();
        if (actor == null || actor.userId() == null) throw new AccessDeniedException("Authenticated user required");
        boolean manager = actor.isPlatformSuperAdmin() || actor.hasRole("BRAND_ADMIN") || actor.hasRole("OPERATIONS_MANAGER");
        if (!manager && !actor.hasRole("TECHNICIAN")) throw new AccessDeniedException("Verification read role required");
        if (commandId == null || commandId <= 0 || page < 0 || size < 1 || size > 50) throw new IllegalArgumentException("Invalid verification query");
        DispenseCommand command = dispense.getCommand(commandId);
        Long tenant = command.getMachine().getTenantId();
        if (tenant == null || (!actor.isPlatformSuperAdmin() && !Objects.equals(tenant, actor.tenantId()))) {
            throw new ResourceNotFoundException("Verification resource not found");
        }
        return records.search(tenant, manager ? null : actor.userId(), AuditAction.SUBMIT_TECHNICAL_VERIFICATION.name(),
                AuditAction.ENTITY_DISPENSE_COMMAND, commandId, null, null,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"))).map(r -> view(r, command));
    }

    public SubmittedView submitted(AuditLog report) {
        return new SubmittedView(report.getId(), report.getEntityId(), "PENDING", report.getCreatedAt());
    }

    private ReportView view(AuditLog report, DispenseCommand command) {
        try {
            var data = json.readTree(report.getNewValues());
            long logId = data.path("evidenceId").longValue();
            if (logId <= 0 || !"MAINTENANCE_LOG".equals(data.path("evidenceType").asText())) throw new IllegalStateException();
            var outcome = com.scentstation.dto.request.TechnicalVerificationRequest.Outcome.valueOf(data.path("verificationOutcome").asText());
            var amount = data.get("actualVolumeMl");
            BigDecimal volume = amount == null || amount.isNull() ? null : amount.decimalValue();
            Long tenant = command.getMachine().getTenantId();
            var decisions = records.findByTenantIdAndEntityTypeAndEntityIdAndActionInOrderByIdDesc(tenant,
                    AuditAction.ENTITY_TECHNICAL_VERIFICATION, report.getId(), DECISIONS);
            if (decisions.size() > 1) throw new IllegalStateException();
            AuditLog decision = decisions.isEmpty() ? null : decisions.getFirst();
            String state = decision == null ? "PENDING" : AuditAction.APPROVE_TECHNICAL_VERIFICATION.name().equals(decision.getAction()) ? "APPROVED" : "REJECTED";
            String reason = decision == null ? null : json.readTree(decision.getNewValues()).path("decisionReason").asText(null);
            String evidence = null;
            Long ticketId = null;
            String ticketTitle = null;
            var log = logs.findById(logId).orElse(null);
            if (log != null && Objects.equals(log.getPerformedByUserId(), report.getUserId()) && "WORK_LOG".equals(log.getAction())) {
                var ticket = tickets.findByIdAndTenantIdAndAssignedToUserId(log.getTicketId(), tenant, report.getUserId()).orElse(null);
                if (ticket != null && Objects.equals(ticket.getMachineId(), command.getMachine().getId())) {
                    var description = json.readTree(log.getDescription()).path("description");
                    if (description.isTextual() && description.asText().startsWith("[DISPENSE #" + command.getId() + "]")) {
                        evidence = description.asText(); ticketId = ticket.getId(); ticketTitle = ticket.getTitle();
                    }
                }
            }
            return new ReportView(report.getId(), command.getId(), report.getUserId(), logId, ticketId, evidence,
                    outcome.name(), volume, state, report.getCreatedAt(), decision == null ? null : decision.getUserId(),
                    decision == null ? null : decision.getCreatedAt(), reason,
                    displayName(report.getUserId(), tenant), decision == null ? null : displayName(decision.getUserId(), tenant), ticketTitle);
        } catch (Exception ex) {
            throw new ResourceConflictException("Stored technical verification cannot be read safely");
        }
    }

    private String displayName(Long id, Long tenant) {
        if (id == null) return null;
        return userRepository.findByIdAndTenant_Id(id, tenant).map(User::getFullName).orElse(null);
    }

    public record SubmittedView(Long reportId, Long commandId, String status, LocalDateTime createdAt) {}
    public record ReportView(Long reportId, Long commandId, Long technicianId, Long maintenanceLogId,
            Long maintenanceTicketId, String evidenceDescription, String outcome, BigDecimal actualVolumeMl,
            String status, LocalDateTime createdAt, Long reviewerId, LocalDateTime decidedAt, String rejectionReason, String technicianName, String reviewerName, String maintenanceTicketTitle) {}
}
