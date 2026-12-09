package com.scentstation.dto.request;

import java.time.LocalDateTime;

public record AuditLogFilterRequest(
        Long tenantId,
        Long actorUserId,
        String action,
        String entityType,
        Long entityId,
        LocalDateTime from,
        LocalDateTime to,
        Integer page,
        Integer size,
        String sort
) {
}
