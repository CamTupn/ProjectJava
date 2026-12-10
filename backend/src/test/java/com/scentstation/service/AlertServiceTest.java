package com.scentstation.service;

import com.scentstation.entity.*;
import com.scentstation.mapper.MonitoringMapper;
import com.scentstation.repository.AlertRepository;
import com.scentstation.repository.MonitoringLockRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertServiceTest {

    @Mock
    private AlertRepository alertRepository;

    @Mock
    private MonitoringLockRepository lockRepository;

    @Spy
    private MonitoringMapper mapper =
            new MonitoringMapper();

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private AlertService alertService;

    private Machine machine;

    @BeforeEach
    void setUp() {
        machine = new Machine();
        machine.setId(1L);
        machine.setTenantId(10L);
        machine.setDeviceIdentity("DEV-001");
    }

    @Test
    void createIfAbsent_shouldCreateWhenNoActiveAlert() {

        when(lockRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(machine));

        when(alertRepository.findActiveAlertsForUpdate(
                eq(1L),
                isNull(),
                eq(AlertType.MACHINE_OFFLINE),
                anySet()
        )).thenReturn(List.of());

        when(alertRepository.save(any(Alert.class)))
                .thenAnswer(i -> i.getArgument(0));

        Alert created = alertService.createIfAbsent(
                machine,
                null,
                AlertType.MACHINE_OFFLINE,
                "Offline"
        );

        assertNotNull(created);
        assertEquals(AlertStatus.OPEN, created.getStatus());
        assertEquals(10L, created.getTenantId());
        assertEquals(AlertType.MACHINE_OFFLINE, created.getType());
        assertNotNull(created.getTriggeredAt());

        verify(lockRepository).findByIdForUpdate(1L);
        verify(alertRepository).save(any(Alert.class));
    }

    @Test
    void createIfAbsent_shouldNotDuplicateWhenActiveAlertExists() {

        Alert existing = Alert.builder()
                .id(5L)
                .tenantId(10L)
                .machine(machine)
                .type(AlertType.MACHINE_OFFLINE)
                .status(AlertStatus.OPEN)
                .build();

        when(lockRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(machine));

        when(alertRepository.findActiveAlertsForUpdate(
                eq(1L),
                isNull(),
                eq(AlertType.MACHINE_OFFLINE),
                anySet()
        )).thenReturn(List.of(existing));

        Alert result = alertService.createIfAbsent(
                machine,
                null,
                AlertType.MACHINE_OFFLINE,
                "Offline"
        );

        assertNull(result);

        verify(alertRepository, never())
                .save(any(Alert.class));
    }

    @Test
    void acknowledge_fromOpen_shouldSucceed() {

        Alert alert = Alert.builder()
                .id(5L)
                .tenantId(10L)
                .machine(machine)
                .type(AlertType.DEVICE_ERROR)
                .status(AlertStatus.OPEN)
                .message("Err")
                .build();

        when(alertRepository.findByIdAndTenantIdForUpdate(
                5L, 10L
        )).thenReturn(Optional.of(alert));

        when(alertRepository.save(any(Alert.class)))
                .thenAnswer(i -> i.getArgument(0));

        var res = alertService.acknowledge(
                5L,
                10L,
                99L
        );

        assertNotNull(res);
        assertEquals(
                AlertStatus.ACKNOWLEDGED,
                res.getStatus()
        );
        assertNotNull(res.getAcknowledgedAt());
        verify(auditLogService).record(AuditAction.ACKNOWLEDGE_ALERT, AuditAction.ENTITY_ALERT, 5L, 10L, 99L, Map.of("alertStatus", "OPEN"), Map.of("alertStatus", "ACKNOWLEDGED"));
    }

    @Test
    void acknowledge_fromResolved_shouldThrowBadRequest() {

        Alert alert = Alert.builder()
                .id(5L)
                .tenantId(10L)
                .machine(machine)
                .type(AlertType.DEVICE_ERROR)
                .status(AlertStatus.RESOLVED)
                .message("Err")
                .build();

        when(alertRepository.findByIdAndTenantIdForUpdate(
                5L, 10L
        )).thenReturn(Optional.of(alert));

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> alertService.acknowledge(
                                5L,
                                10L,
                                99L
                        )
                );

        assertEquals(
                400,
                exception.getStatusCode().value()
        );

        verify(alertRepository, never())
                .save(any(Alert.class));
    }

    @Test
    void acknowledge_otherTenant_shouldReturnNotFound() {

        when(alertRepository.findByIdAndTenantIdForUpdate(
                5L, 20L
        )).thenReturn(Optional.empty());

        ResponseStatusException exception =
                assertThrows(
                        ResponseStatusException.class,
                        () -> alertService.acknowledge(
                                5L,
                                20L,
                                99L
                        )
                );

        assertEquals(
                404,
                exception.getStatusCode().value()
        );

        verify(alertRepository, never())
                .save(any(Alert.class));
    }

    @Test
    void createIfAbsent_shouldLinkDeviceEventAndPreserveSeverity() {

            DeviceEvent event = DeviceEvent.builder()
                            .id(100L)
                            .machine(machine)
                            .eventType("FAULT")
                            .eventCode("PUMP_FAILURE")
                            .severity("ERROR")
                            .build();

            when(lockRepository.findByIdForUpdate(1L))
                            .thenReturn(Optional.of(machine));

            when(alertRepository.findActiveAlertsForUpdate(
                            eq(1L),
                            isNull(),
                            eq(AlertType.DEVICE_ERROR),
                            anySet())).thenReturn(List.of());

            when(alertRepository.save(any(Alert.class)))
                            .thenAnswer(i -> i.getArgument(0));

            Alert created = alertService.createIfAbsent(
                            machine,
                            null,
                            AlertType.DEVICE_ERROR,
                            "Pump motor failure",
                            event,
                            "ERROR");

            assertNotNull(created);
            assertEquals(event, created.getDeviceEvent());
            assertEquals(100L, created.getDeviceEvent().getId());
            assertEquals("ERROR", created.getSeverity());
            assertEquals(AlertStatus.OPEN, created.getStatus());

            verify(alertRepository).save(any(Alert.class));
    }

    @Test
    void createIfAbsent_shouldRejectEventFromAnotherMachine() {

            Machine otherMachine = new Machine();
            otherMachine.setId(2L);

            DeviceEvent event = DeviceEvent.builder()
                            .id(100L)
                            .machine(otherMachine)
                            .severity("ERROR")
                            .build();

            when(lockRepository.findByIdForUpdate(1L))
                            .thenReturn(Optional.of(machine));

            assertThrows(
                            IllegalArgumentException.class,
                            () -> alertService.createIfAbsent(
                                            machine,
                                            null,
                                            AlertType.DEVICE_ERROR,
                                            "Invalid device event",
                                            event,
                                            "ERROR"));

            verifyNoInteractions(alertRepository);
    }

    @Test
    void createIfAbsent_shouldKeepOriginalDeviceEventWhenDuplicate() {

            DeviceEvent firstEvent = DeviceEvent.builder()
                            .id(100L)
                            .machine(machine)
                            .severity("ERROR")
                            .build();

            DeviceEvent secondEvent = DeviceEvent.builder()
                            .id(101L)
                            .machine(machine)
                            .severity("ERROR")
                            .build();

            Alert existing = Alert.builder()
                            .id(5L)
                            .tenantId(10L)
                            .machine(machine)
                            .deviceEvent(firstEvent)
                            .type(AlertType.DEVICE_ERROR)
                            .severity("ERROR")
                            .status(AlertStatus.OPEN)
                            .build();

            when(lockRepository.findByIdForUpdate(1L))
                            .thenReturn(Optional.of(machine));

            when(alertRepository.findActiveAlertsForUpdate(
                            eq(1L),
                            isNull(),
                            eq(AlertType.DEVICE_ERROR),
                            anySet())).thenReturn(List.of(existing));

            Alert result = alertService.createIfAbsent(
                            machine,
                            null,
                            AlertType.DEVICE_ERROR,
                            "Repeated pump failure",
                            secondEvent,
                            "ERROR");

            assertNull(result);
            assertEquals(firstEvent, existing.getDeviceEvent());
            assertEquals("ERROR", existing.getSeverity());

            verify(alertRepository, never())
                            .save(any(Alert.class));
    }
    @Test
    void inventoryCannotResolveTechnicalAlert() {
        Alert alert = Alert.builder().id(50L).tenantId(10L).machine(machine)
                .type(AlertType.MACHINE_OFFLINE).status(AlertStatus.OPEN).build();
        when(alertRepository.findByIdAndTenantIdForUpdate(50L, 10L)).thenReturn(Optional.of(alert));
        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> alertService.resolve(50L, 10L, 5L, java.util.Set.of("INVENTORY_STAFF")));
        assertEquals(AlertStatus.OPEN, alert.getStatus());
        verify(alertRepository, never()).save(any(Alert.class));
        verifyNoInteractions(auditLogService);
    }

    @Test
    void technicianCannotDismissAlert() {
        Alert alert = Alert.builder().id(50L).tenantId(10L).machine(machine)
                .type(AlertType.DEVICE_ERROR).status(AlertStatus.OPEN).build();
        when(alertRepository.findByIdAndTenantIdForUpdate(50L, 10L)).thenReturn(Optional.of(alert));
        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> alertService.dismiss(50L, 10L, 5L, java.util.Set.of("TECHNICIAN")));
        assertEquals(AlertStatus.OPEN, alert.getStatus());
        verify(alertRepository, never()).save(any(Alert.class));
        verifyNoInteractions(auditLogService);
    }
}