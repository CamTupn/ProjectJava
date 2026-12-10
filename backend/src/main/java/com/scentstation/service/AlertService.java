package com.scentstation.service;

import com.scentstation.dto.response.AlertResponse;
import com.scentstation.entity.*;
import com.scentstation.mapper.MonitoringMapper;
import com.scentstation.repository.AlertRepository;
import com.scentstation.repository.MonitoringLockRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class AlertService {

    public static final Set<AlertStatus> ACTIVE_STATUSES =
            EnumSet.of(
                    AlertStatus.OPEN,
                    AlertStatus.ACKNOWLEDGED
            );

    private final AlertRepository alertRepository;
    private final MonitoringMapper mapper;
    private final MonitoringLockRepository lockRepository;
    private final AuditLogService auditLogService;

    @Transactional
    public Alert createIfAbsent(
                    Machine machine,
                    MachineSlot slot,
                    AlertType type,
                    String message) {
            return createIfAbsent(
                            machine,
                            slot,
                            type,
                            message,
                            null,
                            "WARNING");
    }

    @Transactional
    public Alert createIfAbsent(
                    Machine machine,
                    MachineSlot slot,
                    AlertType type,
                    String message,
                    DeviceEvent deviceEvent,
                    String severity) {
            Machine lockedMachine = lockRepository
                            .findByIdForUpdate(machine.getId())
                            .orElseThrow(() -> new ResponseStatusException(
                                            HttpStatus.NOT_FOUND,
                                            "Machine not found"));

            if (slot != null &&
                            !lockedMachine.getId().equals(
                                            slot.getMachine().getId())) {
                    throw new IllegalArgumentException(
                                    "Slot does not belong to machine");
            }

            if (deviceEvent != null &&
                            (deviceEvent.getId() == null ||
                                            deviceEvent.getMachine() == null ||
                                            !lockedMachine.getId().equals(
                                                            deviceEvent.getMachine().getId()))) {
                    throw new IllegalArgumentException(
                                    "Invalid device event for machine");
            }

            String alertSeverity = severity == null || severity.isBlank()
                            ? "WARNING"
                            : severity.trim().toUpperCase(
                                            java.util.Locale.ROOT);

            if (!Set.of(
                            "INFO",
                            "WARNING",
                            "ERROR",
                            "CRITICAL").contains(alertSeverity)) {
                    throw new IllegalArgumentException(
                                    "Invalid alert severity");
            }

            Long slotId = slot != null
                            ? slot.getId()
                            : null;

            List<Alert> existingAlerts = alertRepository.findActiveAlertsForUpdate(
                            lockedMachine.getId(),
                            slotId,
                            type,
                            ACTIVE_STATUSES);

            if (!existingAlerts.isEmpty()) {
                    log.debug(
                                    "Duplicate alert ignored: machineId={}, slotId={}, type={}",
                                    lockedMachine.getId(),
                                    slotId,
                                    type);

                    return null;
            }

            LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

            Alert alert = Alert.builder()
                            .tenantId(lockedMachine.getTenantId())
                            .machine(lockedMachine)
                            .slot(slot)
                            .deviceEvent(deviceEvent)
                            .type(type)
                            .title(type.name().replace('_', ' '))
                            .severity(alertSeverity)
                            .message(message)
                            .status(AlertStatus.OPEN)
                            .triggeredAt(now)
                            .build();

            return alertRepository.save(alert);
    }

    @Transactional
    public void resolveByType(
            Machine machine,
            AlertType type
    ) {
        List<Alert> activeAlerts =
                alertRepository.findByMachineIdAndTypeAndStatusIn(
                        machine.getId(),
                        type,
                        ACTIVE_STATUSES
                );

        LocalDateTime now =
                LocalDateTime.now(ZoneOffset.UTC);

        for (Alert alert : activeAlerts) {
            alert.setStatus(AlertStatus.RESOLVED);
            alert.setResolvedAt(now);
        }

        if (!activeAlerts.isEmpty()) {
            alertRepository.saveAll(activeAlerts);
        }
    }

    @Transactional
    public void resolveBySlotAndType(
                    Machine machine,
                    MachineSlot slot,
                    AlertType type) {
            Machine lockedMachine = lockRepository
                            .findByIdForUpdate(machine.getId())
                            .orElseThrow(() -> new ResponseStatusException(
                                            HttpStatus.NOT_FOUND,
                                            "Machine not found"));

            if (slot != null &&
                            !lockedMachine.getId().equals(
                                            slot.getMachine().getId())) {
                    throw new IllegalArgumentException(
                                    "Slot does not belong to machine");
            }

            Long slotId = slot != null ? slot.getId() : null;

            List<Alert> activeAlerts = alertRepository.findActiveAlertsForUpdate(
                            lockedMachine.getId(),
                            slotId,
                            type,
                            ACTIVE_STATUSES);

            LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

            for (Alert alert : activeAlerts) {
                    alert.setStatus(AlertStatus.RESOLVED);
                    alert.setResolvedAt(now);
            }

            if (!activeAlerts.isEmpty()) {
                    alertRepository.saveAll(activeAlerts);
            }
    }

    @Transactional(readOnly = true)
    public Page<AlertResponse> getAlerts(
            Long tenantId,
            AlertStatus status,
            Long machineId,
            Pageable pageable
    ) {
        Page<Alert> page;

        if (status != null && machineId != null) {

            page = alertRepository
                    .findByTenantIdAndMachineIdAndStatusOrderByCreatedAtDesc(
                            tenantId,
                            machineId,
                            status,
                            pageable
                    );

        } else if (status != null) {

            page = alertRepository
                    .findByTenantIdAndStatusOrderByCreatedAtDesc(
                            tenantId,
                            status,
                            pageable
                    );

        } else if (machineId != null) {

            page = alertRepository
                    .findByTenantIdAndMachineIdOrderByCreatedAtDesc(
                            tenantId,
                            machineId,
                            pageable
                    );

        } else {

            page = alertRepository
                    .findByTenantIdOrderByCreatedAtDesc(
                            tenantId,
                            pageable
                    );
        }

        return page.map(mapper::toAlertResponse);
    }

    @Transactional(readOnly = true)
    public Page<AlertResponse> searchAlerts(Long tenantId, AlertStatus status, Long machineId,
            Long locationId, AlertType type, String severity, String search, Pageable pageable) {
        if (severity != null && !Set.of("INFO", "WARNING", "ERROR", "CRITICAL").contains(severity)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid alert severity");
        }
        String term = search == null || search.isBlank() ? null : search.trim().toLowerCase(java.util.Locale.ROOT);
        Long searchId = null;
        if (term != null) {
            try { searchId = Long.valueOf(term.replaceFirst("^#", "")); } catch (NumberFormatException ignored) { }
        }
        return alertRepository.searchAlerts(tenantId, status, machineId, locationId, type, severity,
                term == null ? null : "%" + term + "%", searchId, pageable).map(mapper::toAlertResponse);
    }

    @Transactional(readOnly = true)
    public List<com.scentstation.dto.response.AlertMachineOption> machineOptions(Long tenantId) {
        return alertRepository.alertMachineOptions(tenantId);
    }

    @Transactional
    public AlertResponse acknowledge(
            Long alertId,
            Long tenantId,
            Long userId
    ) {
        Alert alert = getAlertForTenant(alertId, tenantId);

        if (alert.getStatus() != AlertStatus.OPEN) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only OPEN alerts can be acknowledged"
            );
        }

        AlertStatus previous = alert.getStatus();
        alert.setStatus(AlertStatus.ACKNOWLEDGED);
        alert.setAcknowledgedAt(
                LocalDateTime.now(ZoneOffset.UTC)
        );

        Alert saved = alertRepository.save(alert);
        auditLogService.record(AuditAction.ACKNOWLEDGE_ALERT, AuditAction.ENTITY_ALERT,
                alertId, tenantId, userId, Map.of("alertStatus", previous.name()),
                Map.of("alertStatus", saved.getStatus().name()));
        return mapper.toAlertResponse(saved);
    }

    @Transactional
    public AlertResponse resolve(
            Long alertId, Long tenantId, Long userId, Set<String> roles
    ) {
        Alert alert = getAlertForTenant(alertId, tenantId);
        if (!AlertAccessPolicy.canResolve(roles, alert.getType())) {
            throw new org.springframework.security.access.AccessDeniedException("Cannot resolve this alert type");
        }

        if (!ACTIVE_STATUSES.contains(alert.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Alert cannot be resolved in its current status"
            );
        }

        AlertStatus previous = alert.getStatus();
        alert.setStatus(AlertStatus.RESOLVED);
        alert.setResolvedAt(
                LocalDateTime.now(ZoneOffset.UTC)
        );

        Alert saved = alertRepository.save(alert);
        auditLogService.record(AuditAction.RESOLVE_ALERT, AuditAction.ENTITY_ALERT,
                alertId, tenantId, userId, Map.of("alertStatus", previous.name()),
                Map.of("alertStatus", saved.getStatus().name()));
        return mapper.toAlertResponse(saved);
    }

    @Transactional
    public AlertResponse dismiss(
            Long alertId, Long tenantId, Long userId, Set<String> roles
    ) {
        Alert alert = getAlertForTenant(alertId, tenantId);
        if (!AlertAccessPolicy.canDismiss(roles)) {
            throw new org.springframework.security.access.AccessDeniedException("Only operations managers can dismiss alerts");
        }

        if (!ACTIVE_STATUSES.contains(alert.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Alert cannot be dismissed in its current status"
            );
        }

        AlertStatus previous = alert.getStatus();
        alert.setStatus(AlertStatus.DISMISSED);
        alert.setResolvedAt(
                LocalDateTime.now(ZoneOffset.UTC)
        );

        Alert saved = alertRepository.save(alert);
        auditLogService.record(AuditAction.DISMISS_ALERT, AuditAction.ENTITY_ALERT,
                alertId, tenantId, userId, Map.of("alertStatus", previous.name()),
                Map.of("alertStatus", saved.getStatus().name()));
        return mapper.toAlertResponse(saved);
    }

    private Alert getAlertForTenant(
            Long alertId,
            Long tenantId
    ) {
        return alertRepository
                .findByIdAndTenantIdForUpdate(alertId, tenantId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Alert not found"
                        )
                );
    }
}
