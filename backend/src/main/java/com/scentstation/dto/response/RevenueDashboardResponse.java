package com.scentstation.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record RevenueDashboardResponse(
        LocalDate from,
        LocalDate to,
        String timezone,
        String filterTimestamp,
        String currency,
        long successfulPaymentCount,
        BigDecimal successfulPaymentAmount,
        List<CurrencyTotal> byCurrency,
        long refundedPaymentCount,
        BigDecimal refundedPaymentAmount
) {
    public record CurrencyTotal(
            String currency,
            long count,
            BigDecimal amount
    ) {
    }
}
