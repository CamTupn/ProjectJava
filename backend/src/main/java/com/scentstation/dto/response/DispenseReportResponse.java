package com.scentstation.dto.response;

import com.scentstation.dto.request.ReportGroupBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DispenseReportResponse(
        LocalDate from,
        LocalDate to,
        ReportGroupBy groupBy,
        String timezone,
        String filterTimestamp,
        String successRateUnit,
        long total,
        long success,
        long failed,
        long uncertain,
        long processing,
        long cancelled,
        BigDecimal successRate,
        List<DispenseBucketItem> items
) {
    public record DispenseBucketItem(
            String date,
            long total,
            long success,
            long failed,
            long uncertain,
            long processing,
            long cancelled,
            BigDecimal successRate
    ) {
    }
}
