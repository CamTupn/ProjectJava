package com.scentstation.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record InventoryDashboardResponse(
        long totalSlots,
        long healthySlots,
        long lowStockSlots,
        long emptySlots,
        long unassignedOrInactiveSlots,
        List<RefillNeededSlot> refillNeeded
) {
    public record RefillNeededSlot(
            Long machineId,
            String machineCode,
            Long slotId,
            Integer slotNumber,
            Long productId,
            String productName,
            BigDecimal currentVolumeMl,
            BigDecimal capacityMl,
            BigDecimal lowStockThresholdMl,
            String stockState
    ) {
    }
}
