package com.scentstation.dto.response;

import com.scentstation.entity.AlertStatus;
import com.scentstation.entity.AlertType;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class AlertResponse {
    private Long id;
    private Long tenantId;
    private Long machineId;
    private String machineCode;
    private Long slotId;
    private Integer slotNumber;
    private Long deviceEventId;
    private Long assignedToUserId;
    private AlertType type;
    private String severity;
    private String title;
    private String message;
    private AlertStatus status;
    private LocalDateTime triggeredAt;
    private LocalDateTime acknowledgedAt;
    private LocalDateTime resolvedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}