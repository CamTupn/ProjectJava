package com.scentstation.service;

import com.scentstation.entity.AlertType;
import com.scentstation.entity.Machine;
import com.scentstation.entity.MachineSlot;
import com.scentstation.entity.MachineSlotStatus;
import com.scentstation.entity.Product;
import com.scentstation.repository.InventoryLockRepository;
import com.scentstation.repository.MonitoringLockRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StockAlertServiceTest {

    @Mock
    private MonitoringLockRepository monitoringLockRepository;

    @Mock
    private InventoryLockRepository inventoryLockRepository;

    @Mock
    private AlertService alertService;

    @InjectMocks
    private StockAlertService stockAlertService;

    private Machine machine;
    private MachineSlot slot;

    @BeforeEach
    void setUp() {

        machine = new Machine();
        machine.setId(1L);
        machine.setTenantId(1L);
        machine.setDeviceIdentity("scent-device-0001");

        slot = new MachineSlot();
        slot.setId(1L);
        slot.setMachine(machine);
        slot.setSlotNumber(1);
        slot.setProduct(new Product());

        slot.setStatus(MachineSlotStatus.AVAILABLE);

        slot.setCapacityMl(new BigDecimal("100.00"));

        slot.setCurrentVolumeMl(
                new BigDecimal("80.00")
        );

        slot.setLowStockThresholdMl(
                new BigDecimal("10.00")
        );
    }

    private void mockLocks() {

        when(monitoringLockRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(machine));

        when(inventoryLockRepository.lockById(1L))
                .thenReturn(Optional.of(slot));
    }

    @Test
    void normalStock_shouldResolveStockAlerts() {

        mockLocks();

        stockAlertService.reconcileSlot(1L, 1L);

        verify(alertService).resolveBySlotAndType(
                machine, slot, AlertType.EMPTY_SLOT
        );

        verify(alertService).resolveBySlotAndType(
                machine, slot, AlertType.LOW_STOCK
        );

        verify(alertService, never()).createIfAbsent(
                any(), any(), any(), anyString()
        );
    }

    @Test
    void lowStock_shouldCreateLowStockAlert() {

        slot.setCurrentVolumeMl(new BigDecimal("5.00"));

        mockLocks();

        stockAlertService.reconcileSlot(1L, 1L);

        verify(alertService).createIfAbsent(
                eq(machine),
                eq(slot),
                eq(AlertType.LOW_STOCK),
                anyString()
        );

        verify(alertService).resolveBySlotAndType(
                machine, slot, AlertType.EMPTY_SLOT
        );
    }

    @Test
    void stockEqualToThreshold_shouldCreateLowStockAlert() {

        slot.setCurrentVolumeMl(new BigDecimal("10.00"));

        mockLocks();

        stockAlertService.reconcileSlot(1L, 1L);

        verify(alertService).createIfAbsent(
                eq(machine),
                eq(slot),
                eq(AlertType.LOW_STOCK),
                anyString()
        );
    }

    @Test
    void emptySlot_shouldCreateEmptyAlertAndResolveLowStock() {

        slot.setCurrentVolumeMl(BigDecimal.ZERO);

        mockLocks();

        stockAlertService.reconcileSlot(1L, 1L);

        verify(alertService).resolveBySlotAndType(
                machine, slot, AlertType.LOW_STOCK
        );

        verify(alertService).createIfAbsent(
                eq(machine),
                eq(slot),
                eq(AlertType.EMPTY_SLOT),
                anyString()
        );

        verify(alertService, never()).createIfAbsent(
                eq(machine),
                eq(slot),
                eq(AlertType.LOW_STOCK),
                anyString()
        );
    }

    @Test
    void disabledSlot_shouldResolveStockAlerts() {

        slot.setStatus(MachineSlotStatus.DISABLED);

        mockLocks();

        stockAlertService.reconcileSlot(1L, 1L);

        verify(alertService).resolveBySlotAndType(
                machine, slot, AlertType.LOW_STOCK
        );

        verify(alertService).resolveBySlotAndType(
                machine, slot, AlertType.EMPTY_SLOT
        );

        verify(alertService, never()).createIfAbsent(
                any(), any(), any(), anyString()
        );
    }

    @Test
    void unassignedSlot_shouldNotCreateStockAlert() {

        slot.setProduct(null);
        slot.setCurrentVolumeMl(BigDecimal.ZERO);

        mockLocks();

        stockAlertService.reconcileSlot(1L, 1L);

        verify(alertService).resolveBySlotAndType(
                machine, slot, AlertType.LOW_STOCK
        );

        verify(alertService).resolveBySlotAndType(
                machine, slot, AlertType.EMPTY_SLOT
        );

        verify(alertService, never()).createIfAbsent(
                any(), any(), any(), anyString()
        );
    }

    @Test
    void missingMachine_shouldIgnore() {

        when(monitoringLockRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.empty());

        stockAlertService.reconcileSlot(1L, 1L);

        verifyNoInteractions(
                inventoryLockRepository,
                alertService
        );
    }

    @Test
    void missingSlot_shouldIgnore() {

        when(monitoringLockRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(machine));

        when(inventoryLockRepository.lockById(1L))
                .thenReturn(Optional.empty());

        stockAlertService.reconcileSlot(1L, 1L);

        verifyNoInteractions(alertService);
    }

    @Test
    void slotBelongsToDifferentMachine_shouldIgnore() {

        Machine otherMachine = new Machine();
        otherMachine.setId(2L);

        slot.setMachine(otherMachine);

        mockLocks();

        stockAlertService.reconcileSlot(1L, 1L);

        verifyNoInteractions(alertService);
    }

    @Test
    void negativeVolume_shouldIgnore() {

        slot.setCurrentVolumeMl(new BigDecimal("-1.00"));

        mockLocks();

        stockAlertService.reconcileSlot(1L, 1L);

        verifyNoInteractions(alertService);
    }

    @Test
    void nullMachineId_shouldIgnore() {

        stockAlertService.reconcileSlot(null, 1L);

        verifyNoInteractions(
                monitoringLockRepository,
                inventoryLockRepository,
                alertService
        );
    }

    @Test
    void nullSlotId_shouldIgnore() {

        stockAlertService.reconcileSlot(1L, null);

        verifyNoInteractions(
                monitoringLockRepository,
                inventoryLockRepository,
                alertService
        );
    }

    @Test
    void reconcileSlot_shouldLockMachineBeforeSlot() {

        mockLocks();

        stockAlertService.reconcileSlot(1L, 1L);

        var ordered = inOrder(
                monitoringLockRepository,
                inventoryLockRepository,
                alertService
        );

        ordered.verify(monitoringLockRepository)
                .findByIdForUpdate(1L);

        ordered.verify(inventoryLockRepository)
                .lockById(1L);

        ordered.verify(alertService)
                .resolveBySlotAndType(
                        machine, slot, AlertType.EMPTY_SLOT
                );
    }

    @Test
    void shouldUseIndividualSlotThreshold() {

        slot.setCurrentVolumeMl(new BigDecimal("30.00"));

        slot.setLowStockThresholdMl(new BigDecimal("40.00"));

        mockLocks();

        stockAlertService.reconcileSlot(1L, 1L);

        verify(alertService).createIfAbsent(
                eq(machine),
                eq(slot),
                eq(AlertType.LOW_STOCK),
                anyString()
        );
    }
}
