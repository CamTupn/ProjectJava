package com.scentstation.dto.response;

import java.util.Map;

public record MaintenanceDashboardResponse(
        String scope,
        long total,
        long openUnassigned,
        long openAssigned,
        long inProgress,
        long onHold,
        long resolved,
        long closed,
        long cancelled,
        long assignedToCurrentTechnician,
        Map<String, Long> byStatus
) {
}
