package com.scentstation.dto.response;

import com.scentstation.dto.request.ReportGroupBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record RevenueReportResponse(
        LocalDate from,
        LocalDate to,
        ReportGroupBy groupBy,
        String timezone,
        String filterTimestamp,
        String currency,
        BigDecimal successfulPaymentAmount,
        long successfulPaymentCount,
        List<RevenueDashboardResponse.CurrencyTotal> byCurrency,
        List<RevenueBucketItem> items
) {
    public record RevenueBucketItem(
            String date,
            String currency,
            BigDecimal amount,
            long count
    ) {
    }
}
