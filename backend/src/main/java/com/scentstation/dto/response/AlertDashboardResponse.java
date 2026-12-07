package com.scentstation.dto.response;

import java.util.Map;

public record AlertDashboardResponse(
        long total,
        long open,
        long acknowledged,
        long resolved,
        long dismissed,
        Map<String, Long> bySeverity,
        Map<String, Long> byType
) {
}
