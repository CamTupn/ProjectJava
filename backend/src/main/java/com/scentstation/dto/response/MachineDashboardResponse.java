package com.scentstation.dto.response;

import java.util.Map;

public record MachineDashboardResponse(
        long total,
        long online,
        long offline,
        Map<String, Long> byOperationalStatus
) {
}
