package com.scentstation.scheduler;

import com.scentstation.entity.AlertType;
import com.scentstation.entity.Machine;
import com.scentstation.repository.MonitoringLockRepository;
import com.scentstation.service.AlertService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Component
@ConditionalOnProperty(
        name = "monitoring.scheduler.enabled",
        havingValue = "true",
        matchIfMissing = false
)
@RequiredArgsConstructor
@Slf4j
public class HeartbeatMonitor {

    private final MonitoringLockRepository lockRepository;
    private final AlertService alertService;

    @Value("${monitoring.heartbeat.offline-threshold-seconds:90}")
    private long offlineThresholdSeconds;

    @Scheduled(
        fixedDelayString =
            "${monitoring.heartbeat.check-interval-ms:30000}"
    )
    @Transactional
    public void checkOfflineMachines() {

        LocalDateTime cutoff = LocalDateTime
                .now(ZoneOffset.UTC)
                .minusSeconds(offlineThresholdSeconds);

        List<Long> machineIds =
                lockRepository.findOnlineMachineIdsTimedOut(
                        cutoff
                );

        for (Long machineId : machineIds) {

            Machine machine = lockRepository
                    .findByIdForUpdate(machineId)
                    .orElse(null);

            if (machine == null) {
                continue;
            }

            // Recheck machine status after acquiring the lock.
            if (!"ONLINE".equals(
                    machine.getConnectionStatus())) {
                continue;
            }

            LocalDateTime lastPingAt =
                    machine.getLastPingAt();

            if (lastPingAt == null
                    || !lastPingAt.isBefore(cutoff)) {
                continue;
            }

            // Update connection status only.
            // Preserve the existing operational status.
            machine.setConnectionStatus("OFFLINE");

            lockRepository.save(machine);

            // Create an offline alert if no active alert exists.
            alertService.createIfAbsent(
                    machine,
                    null,
                    AlertType.MACHINE_OFFLINE,
                    "Machine " + machine.getDeviceIdentity()
                            + " has been offline for more than "
                            + offlineThresholdSeconds
                            + " seconds"
            );

            log.info(
                    "Machine marked OFFLINE: "
                            + "machineId={}, "
                            + "deviceIdentity={}, "
                            + "lastPingAt={}",
                    machine.getId(),
                    machine.getDeviceIdentity(),
                    lastPingAt
            );
        }
    }
}