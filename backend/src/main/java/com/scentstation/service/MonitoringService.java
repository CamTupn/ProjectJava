package com.scentstation.service;

import com.scentstation.contract.*;
import com.scentstation.dto.response.*;
import com.scentstation.entity.*;
import com.scentstation.mapper.MonitoringMapper;
import com.scentstation.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Slf4j
public class MonitoringService {

    private final MonitoringLockRepository lockRepository;
    private final MachineSlotRepository machineSlotRepository;
    private final SensorReadingRepository sensorReadingRepository;
    private final DeviceEventRepository deviceEventRepository;
    private final AlertRepository alertRepository;
    private final AlertService alertService;
    private final MonitoringMapper mapper;

    @Value("${monitoring.inventory-mismatch-tolerance-ml:15}")
    private int inventoryMismatchToleranceMl;

    // =====================================================
    // HEARTBEAT
    // =====================================================

    @Transactional
    public void processHeartbeat(Heartbeat hb) {

        Machine machine = lockRepository
                .findByIdForUpdate(hb.machineId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Machine not found: " + hb.machineId()
                        )
                );

        if (!isValidDevice(machine, hb.deviceIdentity())) {
            return;
        }

        LocalDateTime eventTime = toUtc(hb.timestamp());

        if (machine.getLastPingAt() != null
                && eventTime.isBefore(machine.getLastPingAt())) {

            log.debug(
                    "Outdated heartbeat ignored: machineId={}",
                    machine.getId()
            );

            return;
        }

        machine.setLastPingAt(eventTime);
        machine.setConnectionStatus("ONLINE");

        // Do not modify operationalStatus.

        lockRepository.save(machine);

        alertService.resolveByType(
                machine,
                AlertType.MACHINE_OFFLINE
        );
    }

    // =====================================================
    // TELEMETRY
    // =====================================================

    @Transactional
    public void processTelemetry(Telemetry telemetry) {

        Machine machine = lockRepository
                .findByIdForUpdate(telemetry.machineId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Machine not found: "
                                        + telemetry.machineId()
                        )
                );

        if (!isValidDevice(
                machine,
                telemetry.deviceIdentity()
        )) {
            return;
        }

        if (telemetry.sensorType() == null
                || telemetry.sensorType().isBlank()
                || telemetry.sensorValue() == null) {

            log.warn(
                    "Invalid telemetry: machineId={}",
                    machine.getId()
            );

            return;
        }

        MachineSlot slot = null;

        if (telemetry.slotId() != null) {

            slot = machineSlotRepository
                    .findById(telemetry.slotId())
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Slot not found: "
                                            + telemetry.slotId()
                            )
                    );

            if (!machine.getId().equals(
                    slot.getMachine().getId()
            )) {

                log.warn(
                        "Telemetry rejected: slot {} does not belong to machine {}",
                        slot.getId(),
                        machine.getId()
                );

                return;
            }
        }

        SensorReading reading = SensorReading.builder()
                .machine(machine)
                .slot(slot)
                .sensorType(telemetry.sensorType())
                .sensorValue(telemetry.sensorValue())
                .unit(telemetry.unit())
                .recordedAt(toUtc(telemetry.timestamp()))
                .build();

        sensorReadingRepository.save(reading);

        // Sensor readings must never overwrite inventory.

        if (slot != null && isVolumeTelemetry(telemetry)) {
            checkInventoryMismatch(
                    machine,
                    slot,
                    telemetry.sensorValue()
            );
        }
    }

    // =====================================================
    // INVENTORY MISMATCH
    // =====================================================

    private void checkInventoryMismatch(
            Machine machine,
            MachineSlot slot,
            BigDecimal measuredVolume
    ) {

        if (slot.getCurrentVolumeMl() == null
                || measuredVolume == null
                || measuredVolume.signum() < 0) {
            return;
        }

        BigDecimal systemVolume =
                slot.getCurrentVolumeMl();

        BigDecimal difference = systemVolume
                .subtract(measuredVolume)
                .abs();

        BigDecimal tolerance =
                BigDecimal.valueOf(
                        inventoryMismatchToleranceMl
                );

        if (difference.compareTo(tolerance) > 0) {

            alertService.createIfAbsent(
                    machine,
                    slot,
                    AlertType.INVENTORY_MISMATCH,
                    String.format(
                            "Inventory mismatch at slot %d: "
                                    + "system=%s ml, sensor=%s ml",
                            slot.getSlotNumber(),
                            systemVolume.toPlainString(),
                            measuredVolume.toPlainString()
                    )
            );
        }
    }

    private boolean isVolumeTelemetry(Telemetry telemetry) {

            if (telemetry.sensorType() == null) {
                    return false;
            }

            String sensorType = telemetry.sensorType()
                            .trim()
                            .toUpperCase(Locale.ROOT);

            boolean volumeSensor = switch (sensorType) {
                    case "VOLUME",
                                    "VOLUME_ML",
                                    "LIQUID_LEVEL",
                                    "LIQUID_VOLUME",
                                    "MEASURED_VOLUME_ML",
                                    "REMAINING_VOLUME_ML" ->
                            true;

                    default -> false;
            };

            return volumeSensor
                            && "ml".equalsIgnoreCase(
                                            telemetry.unit());
    }

    // =====================================================
    // DEVICE FAULT
    // =====================================================

    @Transactional
    public void processDeviceFault(DeviceFault fault) {

            Machine machine = lockRepository
                            .findByIdForUpdate(fault.machineId())
                            .orElseThrow(() -> new IllegalArgumentException(
                                            "Machine not found: "
                                                            + fault.machineId()));

            if (!isValidDevice(
                            machine,
                            fault.deviceIdentity())) {
                    return;
            }

            String severity = normalizeSeverity(fault.severity());

            DeviceEvent event = DeviceEvent.builder()
                            .machine(machine)
                            .eventType("FAULT")
                            .eventCode(fault.eventCode())
                            .severity(severity)
                            .message(fault.message())
                            .occurredAt(toUtc(fault.timestamp()))
                            .build();

            DeviceEvent savedEvent = deviceEventRepository.save(event);

            alertService.createIfAbsent(
                            machine,
                            null,
                            AlertType.DEVICE_ERROR,
                            "Device error [" + fault.eventCode()
                                            + "]: " + fault.message(),
                            savedEvent,
                            severity);
    }

    // =====================================================
    // DEVICE ACK
    // =====================================================

    @Transactional
    public void processDeviceAck(DeviceAck ack) {

        Machine machine = lockRepository
                .findById(ack.machineId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Machine not found: "
                                        + ack.machineId()
                        )
                );

        if (!isValidDevice(
                machine,
                ack.deviceIdentity()
        )) {
            return;
        }

        DeviceEvent event = DeviceEvent.builder()
                .machine(machine)
                .eventType("ACK")
                .severity("INFO")
                .message(
                        "Command acknowledged: "
                                + ack.commandId()
                )
                .occurredAt(toUtc(ack.timestamp()))
                .build();

        deviceEventRepository.save(event);
    }

    // =====================================================
    // DEVICE RESULT
    // =====================================================

    @Transactional
    public void processDeviceResult(DeviceResult result) {

        Machine machine = lockRepository
                .findById(result.machineId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Machine not found: "
                                        + result.machineId()
                        )
                );

        if (!isValidDevice(
                machine,
                result.deviceIdentity()
        )) {
            return;
        }

        String severity =
                "SUCCESS".equalsIgnoreCase(result.status())
                        ? "INFO"
                        : "ERROR";

        DeviceEvent event = DeviceEvent.builder()
                .machine(machine)
                .eventType("RESULT")
                .payload(result.volumeDispensedMl() == null ? null :
                        "{\"volumeDispensedMl\":" + result.volumeDispensedMl().toPlainString() + "}")
                .eventCode(result.errorCode())
                .severity(severity)
                .message(
                        "Command result ["
                                + result.commandId()
                                + "]: "
                                + result.status()
                )
                .occurredAt(toUtc(result.timestamp()))
                .build();

        deviceEventRepository.save(event);

        // Order, payment, dispense and inventory states
        // remain managed by their respective services.
    }

    // =====================================================
    // MONITORING OVERVIEW
    // =====================================================

    @Transactional(readOnly = true)
    public MonitoringOverviewResponse getOverview(
            Long tenantId
    ) {

        List<Machine> machines =
                lockRepository.findByTenantId(tenantId);

        long total = machines.size();

        long online = machines.stream()
                .filter(machine ->
                        "ONLINE".equals(
                                machine.getConnectionStatus()
                        )
                )
                .count();

        long offline = total - online;

        long openAlerts =
                alertRepository.countByTenantIdAndStatusIn(
                        tenantId,
                        EnumSet.of(AlertStatus.OPEN)
                );

        long acknowledgedAlerts =
                alertRepository.countByTenantIdAndStatusIn(
                        tenantId,
                        EnumSet.of(AlertStatus.ACKNOWLEDGED)
                );

        return MonitoringOverviewResponse.builder()
                .totalMachines(total)
                .onlineMachines(online)
                .offlineMachines(offline)
                .activeAlerts(
                        openAlerts + acknowledgedAlerts
                )
                .openAlerts(openAlerts)
                .acknowledgedAlerts(acknowledgedAlerts)
                .build();
    }

    // =====================================================
    // MACHINE MONITORING
    // =====================================================

    @Transactional(readOnly = true)
    public MachineMonitoringResponse getMachineMonitoring(
            Long machineId,
            Long tenantId
    ) {

        Machine machine = getMachineForTenant(
                machineId,
                tenantId
        );

        long activeAlerts = alertRepository
                .findByTenantIdAndMachineIdOrderByCreatedAtDesc(
                        tenantId,
                        machineId,
                        Pageable.unpaged()
                )
                .stream()
                .filter(alert ->
                        AlertService.ACTIVE_STATUSES
                                .contains(alert.getStatus())
                )
                .count();

        return MachineMonitoringResponse.builder()
                .machineId(machine.getId())
                .machineCode(machine.getMachineCode())
                .deviceIdentity(machine.getDeviceIdentity())
                .connectionStatus(machine.getConnectionStatus())
                .operationalStatus(machine.getOperationalStatus())
                .lastPingAt(machine.getLastPingAt())
                .activeAlertCount(activeAlerts)
                .build();
    }

    // =====================================================
    // SENSOR READING HISTORY
    // =====================================================

    @Transactional(readOnly = true)
    public Page<SensorReadingResponse> getSensorReadings(
            Long machineId,
            Long tenantId,
            Pageable pageable
    ) {

        getMachineForTenant(machineId, tenantId);

        return sensorReadingRepository
                .findByTenantIdAndMachineIdOrderByRecordedAtDesc(
                        tenantId,
                        machineId,
                        pageable
                )
                .map(mapper::toSensorReadingResponse);
    }

    // =====================================================
    // DEVICE EVENT HISTORY
    // =====================================================

    @Transactional(readOnly = true)
    public Page<DeviceEventResponse> getDeviceEvents(
            Long machineId,
            Long tenantId,
            Pageable pageable
    ) {

        getMachineForTenant(machineId, tenantId);

        return deviceEventRepository
                .findByTenantIdAndMachineIdOrderByOccurredAtDesc(
                        tenantId,
                        machineId,
                        pageable
                )
                .map(mapper::toDeviceEventResponse);
    }

    // =====================================================
    // HELPERS
    // =====================================================

    private Machine getMachineForTenant(
            Long machineId,
            Long tenantId
    ) {

        return lockRepository
                .findByIdAndTenantId(machineId, tenantId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Machine not found"
                        )
                );
    }

    private boolean isValidDevice(
            Machine machine,
            String deviceIdentity
    ) {

        if (deviceIdentity == null
                || deviceIdentity.isBlank()
                || !Objects.equals(
                        machine.getDeviceIdentity(),
                        deviceIdentity
                )) {

            log.warn(
                    "Device identity mismatch: machineId={}, expected={}, actual={}",
                    machine.getId(),
                    machine.getDeviceIdentity(),
                    deviceIdentity
            );

            return false;
        }

        return true;
    }

    private LocalDateTime toUtc(Instant timestamp) {

        Instant effectiveTimestamp =
                timestamp != null
                        ? timestamp
                        : Instant.now();

        return LocalDateTime.ofInstant(
                effectiveTimestamp,
                ZoneOffset.UTC
        );
    }

    private String normalizeSeverity(String severity) {

        if (severity == null || severity.isBlank()) {
            return "ERROR";
        }

        return switch (
                severity.trim().toUpperCase(Locale.ROOT)
        ) {
            case "INFO" -> "INFO";
            case "WARN", "WARNING" -> "WARNING";
            case "ERROR" -> "ERROR";
            case "CRITICAL" -> "CRITICAL";
            default -> "ERROR";
        };
    }
}
