package com.scentstation.service;

import com.scentstation.entity.AlertType;
import com.scentstation.entity.Machine;
import com.scentstation.entity.MachineSlot;
import com.scentstation.entity.MachineSlotStatus;
import com.scentstation.repository.InventoryLockRepository;
import com.scentstation.repository.MonitoringLockRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class StockAlertService {

    private final MonitoringLockRepository monitoringLockRepository;
    private final InventoryLockRepository inventoryLockRepository;
    private final AlertService alertService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void reconcileSlot(Long machineId, Long slotId) {

        if (machineId == null || slotId == null) {
            return;
        }

        // Lock order: Machine -> Slot -> Alert
        Machine machine = monitoringLockRepository
                .findByIdForUpdate(machineId)
                .orElse(null);

        if (machine == null) {
            return;
        }

        MachineSlot slot = inventoryLockRepository
                .lockById(slotId)
                .orElse(null);

        if (slot == null
                || slot.getMachine() == null
                || !machineId.equals(slot.getMachine().getId())) {
            return;
        }

        // Unassigned or disabled slots do not require stock alerts.
        if (slot.getProduct() == null
                || slot.getStatus() == MachineSlotStatus.DISABLED) {

            resolveStockAlerts(machine, slot);
            return;
        }

        BigDecimal currentVolume = slot.getCurrentVolumeMl();

        BigDecimal threshold = slot.getLowStockThresholdMl();

        if (currentVolume == null
                || currentVolume.signum() < 0) {
            return;
        }

        // Empty slot
        if (currentVolume.signum() == 0) {

            alertService.resolveBySlotAndType(
                    machine,
                    slot,
                    AlertType.LOW_STOCK
            );

            alertService.createIfAbsent(
                    machine,
                    slot,
                    AlertType.EMPTY_SLOT,
                    "Slot " + slot.getSlotNumber()
                            + " is empty (0 ml)"
            );

            return;
        }

        // Slot is no longer empty.
        alertService.resolveBySlotAndType(
                machine,
                slot,
                AlertType.EMPTY_SLOT
        );

        if (threshold == null || threshold.signum() < 0) {
            return;
        }

        // Low stock based on individual slot threshold.
        if (currentVolume.compareTo(threshold) <= 0) {

            alertService.createIfAbsent(
                    machine,
                    slot,
                    AlertType.LOW_STOCK,
                    "Slot " + slot.getSlotNumber()
                            + " has low stock: "
                            + currentVolume.stripTrailingZeros()
                                    .toPlainString()
                            + " ml remaining"
            );

            return;
        }

        // Stock has recovered after refill.
        alertService.resolveBySlotAndType(
                machine,
                slot,
                AlertType.LOW_STOCK
        );
    }

    private void resolveStockAlerts(
            Machine machine,
            MachineSlot slot
    ) {

        alertService.resolveBySlotAndType(
                machine,
                slot,
                AlertType.LOW_STOCK
        );

        alertService.resolveBySlotAndType(
                machine,
                slot,
                AlertType.EMPTY_SLOT
        );
    }
}
