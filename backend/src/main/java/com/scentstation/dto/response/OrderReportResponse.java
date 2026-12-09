package com.scentstation.dto.response;

import com.scentstation.dto.request.ReportGroupBy;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record OrderReportResponse(
        LocalDate from,
        LocalDate to,
        ReportGroupBy groupBy,
        String timezone,
        String filterTimestamp,
        long total,
        Map<String, Long> byStatus,
        List<OrderBucketItem> items
) {
    public record OrderBucketItem(
            String date,
            long total,
            Map<String, Long> byStatus
    ) {
    }
}
