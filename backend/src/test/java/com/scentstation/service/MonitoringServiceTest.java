package com.scentstation.service;

import com.scentstation.contract.Heartbeat;
import com.scentstation.entity.AlertType;
import com.scentstation.entity.Machine;
import com.scentstation.mapper.MonitoringMapper;
import com.scentstation.repository.*;
import com.scentstation.contract.DeviceFault;
import com.scentstation.entity.DeviceEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MonitoringServiceTest {

    @Mock
    private MonitoringLockRepository lockRepository;

    @Mock
    private MachineSlotRepository machineSlotRepository;

    @Mock
    private SensorReadingRepository sensorReadingRepository;

    @Mock
    private DeviceEventRepository deviceEventRepository;

    @Mock
    private AlertRepository alertRepository;

    @Mock
    private AlertService alertService;

    @Spy
    private MonitoringMapper mapper = new MonitoringMapper();

    @InjectMocks
    private MonitoringService monitoringService;

    @Test
    void processHeartbeat_validReconnect_shouldSetOnlineAndResolveOfflineAlert() {

        Machine m = new Machine();
        m.setId(1L);
        m.setDeviceIdentity("KIOSK-01");
        m.setConnectionStatus("OFFLINE");
        m.setOperationalStatus("ACTIVE");

        Heartbeat hb = new Heartbeat(
                1L,
                "KIOSK-01",
                Instant.now()
        );

        when(lockRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(m));

        monitoringService.processHeartbeat(hb);

        assertEquals("ONLINE", m.getConnectionStatus());
        assertEquals("ACTIVE", m.getOperationalStatus());

        verify(alertService)
                .resolveByType(m, AlertType.MACHINE_OFFLINE);
    }

    @Test
    void processHeartbeat_wrongDeviceIdentity_shouldIgnore() {

        Machine m = new Machine();
        m.setId(1L);
        m.setDeviceIdentity("KIOSK-01");
        m.setConnectionStatus("OFFLINE");

        Heartbeat hb = new Heartbeat(
                1L,
                "FAKE-DEVICE",
                Instant.now()
        );

        when(lockRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(m));

        monitoringService.processHeartbeat(hb);

        assertEquals("OFFLINE", m.getConnectionStatus());

        verify(alertService, never())
                .resolveByType(any(), any());
    }

    @Test
    void processDeviceFault_shouldPersistEventAndPassSeverityToAlert() {

            Machine machine = new Machine();
            machine.setId(1L);
            machine.setTenantId(10L);
            machine.setDeviceIdentity("KIOSK-01");

            DeviceFault fault = new DeviceFault(
                            1L,
                            "KIOSK-01",
                            "PUMP_FAILURE",
                            "Pump motor failure",
                            "ERROR",
                            Instant.now());

            when(lockRepository.findByIdForUpdate(1L))
                            .thenReturn(Optional.of(machine));

            when(deviceEventRepository.save(any(DeviceEvent.class)))
                            .thenAnswer(invocation -> {
                                    DeviceEvent event = invocation.getArgument(0);
                                    event.setId(100L);
                                    return event;
                            });

            monitoringService.processDeviceFault(fault);

            var captor = org.mockito.ArgumentCaptor
                            .forClass(DeviceEvent.class);

            verify(deviceEventRepository).save(captor.capture());

            DeviceEvent saved = captor.getValue();

            assertEquals(100L, saved.getId());
            assertEquals("FAULT", saved.getEventType());
            assertEquals("PUMP_FAILURE", saved.getEventCode());
            assertEquals("ERROR", saved.getSeverity());
            assertEquals("Pump motor failure", saved.getMessage());

            verify(alertService).createIfAbsent(
                            eq(machine),
                            isNull(),
                            eq(AlertType.DEVICE_ERROR),
                            anyString(),
                            same(saved),
                            eq("ERROR"));
    }

    @Test
    void processDeviceFault_wrongIdentity_shouldNotPersistOrCreateAlert() {

            Machine machine = new Machine();
            machine.setId(1L);
            machine.setDeviceIdentity("KIOSK-01");

            DeviceFault fault = new DeviceFault(
                            1L,
                            "FAKE-DEVICE",
                            "PUMP_FAILURE",
                            "Invalid device",
                            "ERROR",
                            Instant.now());

            when(lockRepository.findByIdForUpdate(1L))
                            .thenReturn(Optional.of(machine));

            monitoringService.processDeviceFault(fault);

            verifyNoInteractions(deviceEventRepository);
            verifyNoInteractions(alertService);
    }
}