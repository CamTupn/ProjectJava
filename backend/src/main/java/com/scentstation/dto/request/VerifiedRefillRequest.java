package com.scentstation.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Records physical refill only after an authenticated device reading matches the new total. */
public record VerifiedRefillRequest(
        @NotNull @Positive Long slotId,
        @NotNull @Positive Long expectedProductId,
        @NotNull @DecimalMin("0.00") @Digits(integer=6, fraction=2) BigDecimal expectedCurrentVolumeMl,
        @NotNull @DecimalMin(value="0.00", inclusive=false) @Digits(integer=6, fraction=2) BigDecimal volumeMl,
        @Size(max=700) String notes,
        @NotNull @AssertTrue Boolean physicallyRefilled
) {}
