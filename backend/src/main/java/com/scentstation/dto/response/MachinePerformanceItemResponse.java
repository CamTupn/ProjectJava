package com.scentstation.dto.response;

import java.math.BigDecimal;

public record MachinePerformanceItemResponse(
        Long machineId,
        String machineCode,
        Long tenantId,
        String connectionStatus,
        String operationalStatus,
        long orderCount,
        Long successfulPaymentCount,
        BigDecimal successfulPaymentAmount,
        String currency,
        long dispenseTotal,
        long dispenseSuccess,
        long dispenseFailed,
        long dispenseUncertain,
        long dispenseProcessing,
        BigDecimal dispenseSuccessRate,
        long alertCount,
        long openAlertCount
) {
}
