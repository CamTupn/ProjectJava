package com.scentstation.dto.response;

import java.math.BigDecimal;

public record KioskProductResponse(
        Long slotId,
        Integer slotNumber,
        Long productId,
        String name,
        String description,
        String fragranceNotes,
        String imageUrl,
        BigDecimal price,
        String currency,
        BigDecimal volumePerSprayMl,
        boolean available,
        String availabilityReason
) {
    public KioskProductResponse(Long slotId, Integer slotNumber, Long productId, String name,
            String description, String fragranceNotes, String imageUrl, BigDecimal price, String currency,
            BigDecimal volumePerSprayMl, boolean available) {
        this(slotId,slotNumber,productId,name,description,fragranceNotes,imageUrl,price,currency,volumePerSprayMl,available,
                available ? null : "UNAVAILABLE");
    }
}
