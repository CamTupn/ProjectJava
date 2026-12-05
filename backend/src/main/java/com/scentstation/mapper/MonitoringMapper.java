package com.scentstation.mapper;

import com.scentstation.dto.response.AlertResponse;
import com.scentstation.dto.response.DeviceEventResponse;
import com.scentstation.dto.response.SensorReadingResponse;
import com.scentstation.entity.Alert;
import com.scentstation.entity.DeviceEvent;
import com.scentstation.entity.SensorReading;

import org.springframework.stereotype.Component;

@Component
public class MonitoringMapper {

    public AlertResponse toAlertResponse(Alert alert) {

        return AlertResponse.builder()
                .id(alert.getId())
                .tenantId(alert.getTenantId())
                .machineId(alert.getMachine() != null ? alert.getMachine().getId(): null)
                .machineCode(alert.getMachine() != null ? alert.getMachine().getMachineCode(): null)

                .slotId(alert.getSlot() != null ? alert.getSlot().getId(): null)
                .slotNumber(alert.getSlot() != null ? alert.getSlot().getSlotNumber(): null)
                .deviceEventId(alert.getDeviceEvent() != null? alert.getDeviceEvent().getId() : null)
                .assignedToUserId(alert.getAssignedToUserId())
                .type(alert.getType())
                .severity(alert.getSeverity())
                .title(alert.getTitle())
                .message(alert.getMessage())
                .status(alert.getStatus())
                .triggeredAt(alert.getTriggeredAt())
                .acknowledgedAt(alert.getAcknowledgedAt())
                .resolvedAt(alert.getResolvedAt())
                .createdAt(alert.getCreatedAt())
                .updatedAt(alert.getUpdatedAt())
                .build();
    }

    public SensorReadingResponse toSensorReadingResponse(
            SensorReading reading
    ) {

        return SensorReadingResponse.builder()

                .id(reading.getId())
                .machineId(reading.getMachine().getId())
                .slotId(
                        reading.getSlot() != null
                                ? reading.getSlot().getId()
                                : null
                )
                .sensorType(reading.getSensorType())
                .sensorValue(reading.getSensorValue())
                .unit(reading.getUnit())
                .recordedAt(reading.getRecordedAt())
                .build();
    }
    public DeviceEventResponse toDeviceEventResponse(
            DeviceEvent event
    ) {

        return DeviceEventResponse.builder()

                .id(event.getId())

                .machineId(event.getMachine().getId())

                .eventType(event.getEventType())

                .eventCode(event.getEventCode())

                .severity(event.getSeverity())

                .message(event.getMessage())

                .payload(event.getPayload())

                .occurredAt(event.getOccurredAt())

                .receivedAt(event.getReceivedAt())

                .build();
    }
}