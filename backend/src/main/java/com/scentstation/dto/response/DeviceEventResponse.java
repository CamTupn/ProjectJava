package com.scentstation.dto.response;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class DeviceEventResponse {
    private Long id;
    private Long machineId;
    private String eventType;
    private String eventCode;
    private String severity;
    private String message;
    private String payload;
    private LocalDateTime occurredAt;
    private LocalDateTime receivedAt;
}