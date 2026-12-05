package com.scentstation.scheduler;

import com.scentstation.contract.InventoryChanged;
import com.scentstation.service.StockAlertService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@ConditionalOnProperty(
        name = "monitoring.scheduler.enabled",
        havingValue = "true",
        matchIfMissing = false
)
@RequiredArgsConstructor
@Slf4j
public class InventoryAlertEventHandler {

    private final StockAlertService stockAlertService;

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void onInventoryChanged(InventoryChanged event) {

        try {

            stockAlertService.reconcileSlot(
                    event.machineId(),
                    event.slotId()
            );

        } catch (Exception e) {

            log.error(
                    "Inventory alert reconciliation failed: "
                            + "machineId={}, slotId={}",
                    event.machineId(),
                    event.slotId(),
                    e
            );
        }
    }
}
