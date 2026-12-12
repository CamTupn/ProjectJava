package com.scentstation.dto.response;

import java.time.LocalDateTime;

public record MaintenanceLogResponse(Long id, Long ticketId, Long performedByUserId,
                                     String action, String description, LocalDateTime createdAt, String performedByName) {
    public MaintenanceLogResponse(Long id, Long ticketId, Long performedByUserId, String action, String description, LocalDateTime createdAt) {
        this(id, ticketId, performedByUserId, action, description, createdAt, null);
    }
}
