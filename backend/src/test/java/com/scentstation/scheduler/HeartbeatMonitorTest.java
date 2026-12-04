package com.scentstation.scheduler;

import com.scentstation.entity.AlertType;
import com.scentstation.entity.Machine;
import com.scentstation.repository.MonitoringLockRepository;
import com.scentstation.service.AlertService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HeartbeatMonitorTest {

    @Mock
    private MonitoringLockRepository lockRepository;

    @Mock
    private AlertService alertService;

    @InjectMocks
    private HeartbeatMonitor heartbeatMonitor;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                heartbeatMonitor,
                "offlineThresholdSeconds",
                90L
        );
    }

    // ==========================================
    // 1. EXPIRED HEARTBEAT
    // ==========================================

    @Test
    void shouldMarkTimedOutMachineOffline() {

        Machine machine = createMachine(
                "ONLINE",
                "ACTIVE",
                120
        );

        mockCandidate(machine);

        heartbeatMonitor.checkOfflineMachines();

        assertEquals(
                "OFFLINE",
                machine.getConnectionStatus()
        );

        assertEquals(
                "ACTIVE",
                machine.getOperationalStatus()
        );

        verify(lockRepository).save(machine);

        verify(alertService).createIfAbsent(
                eq(machine),
                isNull(),
                eq(AlertType.MACHINE_OFFLINE),
                anyString()
        );
    }

    // ==========================================
    // 2. NO TIMED OUT MACHINES
    // ==========================================

    @Test
    void shouldDoNothingWhenNoMachineTimedOut() {

        when(lockRepository
                .findOnlineMachineIdsTimedOut(any()))
                .thenReturn(List.of());

        heartbeatMonitor.checkOfflineMachines();

        verify(lockRepository, never())
                .findByIdForUpdate(anyLong());

        verify(lockRepository, never())
                .save(any(Machine.class));

        verifyNoInteractions(alertService);
    }

    // ==========================================
    // 3. MACHINE NO LONGER EXISTS
    // ==========================================

    @Test
    void shouldSkipMachineWhenNotFoundAfterLock() {

        when(lockRepository
                .findOnlineMachineIdsTimedOut(any()))
                .thenReturn(List.of(1L));

        when(lockRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.empty());

        heartbeatMonitor.checkOfflineMachines();

        verify(lockRepository, never())
                .save(any(Machine.class));

        verifyNoInteractions(alertService);
    }

    // ==========================================
    // 4. MACHINE ALREADY OFFLINE
    // ==========================================

    @Test
    void shouldSkipMachineAlreadyOffline() {

        Machine machine = createMachine(
                "OFFLINE",
                "ACTIVE",
                120
        );

        mockCandidate(machine);

        heartbeatMonitor.checkOfflineMachines();

        assertEquals(
                "OFFLINE",
                machine.getConnectionStatus()
        );

        verify(lockRepository, never())
                .save(any(Machine.class));

        verifyNoInteractions(alertService);
    }

    // ==========================================
    // 5. HEARTBEAT UPDATED BEFORE LOCK
    // ==========================================

    @Test
    void shouldSkipMachineWithRecentHeartbeatAfterLock() {

        Machine machine = createMachine(
                "ONLINE",
                "ACTIVE",
                10
        );

        mockCandidate(machine);

        heartbeatMonitor.checkOfflineMachines();

        assertEquals(
                "ONLINE",
                machine.getConnectionStatus()
        );

        verify(lockRepository, never())
                .save(any(Machine.class));

        verifyNoInteractions(alertService);
    }

    // ==========================================
    // 6. NULL LAST PING
    // ==========================================

    @Test
    void shouldSkipMachineWithNullLastPing() {

        Machine machine = createMachine(
                "ONLINE",
                "ACTIVE",
                120
        );

        machine.setLastPingAt(null);

        mockCandidate(machine);

        heartbeatMonitor.checkOfflineMachines();

        assertEquals(
                "ONLINE",
                machine.getConnectionStatus()
        );

        verify(lockRepository, never())
                .save(any(Machine.class));

        verifyNoInteractions(alertService);
    }

    // ==========================================
    // 7. PRESERVE OPERATIONAL STATUS
    // ==========================================

    @Test
    void shouldPreserveOperationalStatus() {

        Machine machine = createMachine(
                "ONLINE",
                "MAINTENANCE",
                120
        );

        mockCandidate(machine);

        heartbeatMonitor.checkOfflineMachines();

        assertEquals(
                "OFFLINE",
                machine.getConnectionStatus()
        );

        assertEquals(
                "MAINTENANCE",
                machine.getOperationalStatus()
        );

        verify(lockRepository).save(machine);

        verify(alertService).createIfAbsent(
                eq(machine),
                isNull(),
                eq(AlertType.MACHINE_OFFLINE),
                anyString()
        );
    }

    // ==========================================
    // 8. REPEATED SCHEDULER EXECUTION
    // ==========================================

    @Test
    void shouldNotCreateAnotherAlertForOfflineMachine() {

        Machine machine = createMachine(
                "ONLINE",
                "ACTIVE",
                120
        );

        mockCandidate(machine);

        heartbeatMonitor.checkOfflineMachines();

        heartbeatMonitor.checkOfflineMachines();

        assertEquals(
                "OFFLINE",
                machine.getConnectionStatus()
        );

        verify(lockRepository, times(1))
                .save(machine);

        verify(alertService, times(1))
                .createIfAbsent(
                        eq(machine),
                        isNull(),
                        eq(AlertType.MACHINE_OFFLINE),
                        anyString()
                );
    }

    // ==========================================
    // TEST HELPERS
    // ==========================================

    private Machine createMachine(
            String connectionStatus,
            String operationalStatus,
            long secondsSinceLastPing
    ) {

        Machine machine = new Machine();

        machine.setId(1L);
        machine.setTenantId(1L);
        machine.setMachineCode("KIOSK-01");
        machine.setDeviceIdentity("scent-device-0001");
        machine.setConnectionStatus(connectionStatus);
        machine.setOperationalStatus(operationalStatus);

        machine.setLastPingAt(
                LocalDateTime.now(ZoneOffset.UTC)
                        .minusSeconds(secondsSinceLastPing)
        );

        return machine;
    }

    private void mockCandidate(Machine machine) {

        when(lockRepository
                .findOnlineMachineIdsTimedOut(any()))
                .thenReturn(List.of(machine.getId()));

        when(lockRepository
                .findByIdForUpdate(machine.getId()))
                .thenReturn(Optional.of(machine));
    }
}