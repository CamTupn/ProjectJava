package com.scentstation.dto.response;

import java.time.LocalDate;
import java.util.Map;

public record OrderDashboardResponse(
        LocalDate from,
        LocalDate to,
        String timezone,
        String filterTimestamp,
        long total,
        Map<String, Long> byStatus
) {
}
