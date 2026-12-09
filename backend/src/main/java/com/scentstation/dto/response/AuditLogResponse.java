package com.scentstation.dto.response;

import java.time.LocalDateTime;
import java.util.Map;

public record AuditLogResponse(
        Long id,
        Long tenantId,
        Long actorUserId,
        String action,
        String entityType,
        Long entityId,
        Map<String, Object> oldValues,
        Map<String, Object> newValues,
        LocalDateTime createdAt
) {
}
