package com.scentstation.dto.response;

import com.scentstation.entity.MaintenancePriority;
import com.scentstation.entity.MaintenanceTicketStatus;
import java.time.LocalDateTime;

public record MaintenanceTicketResponse(
        Long id, Long tenantId, Long machineId, Long alertId, Long reportedByUserId,
        Long assignedToUserId, String title, String description, MaintenancePriority priority,
        MaintenanceTicketStatus status, LocalDateTime openedAt, LocalDateTime startedAt,
        LocalDateTime resolvedAt, LocalDateTime createdAt, LocalDateTime updatedAt,
        MachineSummary machine, AlertSummary alert, UserSummary reporter, UserSummary assignee,
        String resolutionDescription, String result) {
    public record MachineSummary(Long id, String machineCode) {}
    public record AlertSummary(Long id, String title, String status) {}
    public record UserSummary(Long id, String fullName) {}
}
