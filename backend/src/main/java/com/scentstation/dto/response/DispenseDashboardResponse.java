package com.scentstation.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DispenseDashboardResponse(
        LocalDate from,
        LocalDate to,
        String timezone,
        String filterTimestamp,
        String successRateUnit,
        long total,
        long success,
        long failed,
        long uncertain,
        long processing,
        long cancelled,
        BigDecimal successRate
) {
}
