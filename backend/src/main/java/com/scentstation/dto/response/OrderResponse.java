package com.scentstation.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderResponse(
        Long id,
        Long tenantId,
        Long machineId,
        Long slotId,
        Long productId,
        String productName,
        BigDecimal unitPrice,
        String currency,
        String status,
        LocalDateTime expiresAt,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,

        String tenantName,
        String tenantCode,
        String machineCode,
        String locationName,
        Integer slotNumber
) {

    // Backward-compatible constructor
    public OrderResponse(
            Long id,
            Long tenantId,
            Long machineId,
            Long slotId,
            Long productId,
            String productName,
            BigDecimal unitPrice,
            String currency,
            String status,
            LocalDateTime expiresAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this(
                id,
                tenantId,
                machineId,
                slotId,
                productId,
                productName,
                unitPrice,
                currency,
                status,
                expiresAt,
                createdAt,
                updatedAt,
                null,
                null,
                null,
                null,
                null
        );
    }
}
