package com.scentstation.dto.response;

import lombok.Builder;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class SensorReadingResponse {
    private Long id;
    private Long machineId;
    private Long slotId;
    private String sensorType;
    private BigDecimal sensorValue;
    private String unit;
    private LocalDateTime recordedAt;
}