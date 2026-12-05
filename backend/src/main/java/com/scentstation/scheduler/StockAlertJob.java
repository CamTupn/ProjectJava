package com.scentstation.scheduler;

import com.scentstation.repository.MachineSlotRepository;
import com.scentstation.service.StockAlertService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnProperty(
        name = "monitoring.scheduler.enabled",
        havingValue = "true",
        matchIfMissing = false
)
@RequiredArgsConstructor
@Slf4j
public class StockAlertJob {

    private final MachineSlotRepository machineSlotRepository;
    private final StockAlertService stockAlertService;

    @Scheduled(
        fixedDelayString =
            "${monitoring.stock.check-interval-ms:60000}"
    )
    public void checkSlotStockLevels() {

        List<Object[]> candidates =
                machineSlotRepository.findStockAlertCandidates();

        for (Object[] candidate : candidates) {

            Long machineId = (Long) candidate[0];
            Long slotId = (Long) candidate[1];

            try {

                stockAlertService.reconcileSlot(
                        machineId,
                        slotId
                );

            } catch (Exception e) {

                log.error(
                        "Stock alert reconciliation failed: "
                                + "machineId={}, slotId={}",
                        machineId,
                        slotId,
                        e
                );
            }
        }
    }
}
