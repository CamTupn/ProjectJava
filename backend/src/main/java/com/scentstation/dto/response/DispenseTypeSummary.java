package com.scentstation.dto.response;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

/** Breakdown of commands by type; rates exclude unresolved and cancelled commands. */
public record DispenseTypeSummary(long total, long success, long failed, long uncertain,
                                  long processing, long cancelled, BigDecimal successRate) {
    public static final class Counter {
        private final Map<String, long[]> counts = new LinkedHashMap<>();

        public Counter() {
            counts.put("CUSTOMER_ORDER", new long[6]);
            counts.put("DIAGNOSTIC", new long[6]);
        }

        public void add(String type, String status, long count) {
            long[] c = counts.computeIfAbsent(type, key -> new long[6]);
            c[0] += count;
            switch (status) {
                case "SUCCESS" -> c[1] += count;
                case "FAILED" -> c[2] += count;
                case "UNCERTAIN" -> c[3] += count;
                case "PENDING", "SENT", "ACKNOWLEDGED" -> c[4] += count;
                case "CANCELLED" -> c[5] += count;
                default -> { }
            }
        }

        public Map<String, DispenseTypeSummary> snapshot() {
            Map<String, DispenseTypeSummary> result = new LinkedHashMap<>();
            counts.forEach((type, c) -> {
                BigDecimal rate = c[1] + c[2] == 0 ? BigDecimal.ZERO.setScale(2)
                        : BigDecimal.valueOf(c[1]).multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(c[1] + c[2]), 2, RoundingMode.HALF_UP);
                result.put(type, new DispenseTypeSummary(c[0], c[1], c[2], c[3], c[4], c[5], rate));
            });
            return result;
        }
    }
}
