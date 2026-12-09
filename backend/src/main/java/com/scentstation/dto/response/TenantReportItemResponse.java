package com.scentstation.dto.response;

import java.math.BigDecimal;

public record TenantReportItemResponse(
        Long tenantId,
        String tenantCode,
        String tenantName,
        String tenantStatus,
        long machineTotal,
        long machineOnline,
        long orderCount,
        long successfulPaymentCount,
        BigDecimal successfulPaymentAmount,
        String currency
) {
}
