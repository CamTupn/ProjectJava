package com.scentstation.dto.response;

import com.scentstation.entity.DispenseExecution;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import com.fasterxml.jackson.databind.ObjectMapper;

public record DispenseExecutionResponse(Long id, Long commandId, String executionStatus,
                                        String errorCode, LocalDateTime recordedAt, BigDecimal volumeDispensedMl) {
    public static DispenseExecutionResponse from(DispenseExecution e) {
        return new DispenseExecutionResponse(e.getId(), e.getCommand().getId(),
                e.getExecutionStatus().name(), e.getErrorCode(), e.getRecordedAt(), actualVolume(e.getHardwareTelemetry()));
    }
    private static BigDecimal actualVolume(String telemetry) {
        if (telemetry == null) return null;
        try {
            var volume = new ObjectMapper().readTree(telemetry).path("volumeDispensedMl");
            return volume.isNumber() && volume.decimalValue().signum() >= 0 ? volume.decimalValue() : null;
        } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
            return null;
        }
    }
}
