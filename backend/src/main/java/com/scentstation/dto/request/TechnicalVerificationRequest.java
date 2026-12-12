package com.scentstation.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** A technician's report, not authorization to change a command. */
public record TechnicalVerificationRequest(
        @NotNull @Positive Long maintenanceLogId,
        @NotNull Outcome outcome,
        @DecimalMin("0.00") @Digits(integer = 6, fraction = 2) BigDecimal actualVolumeMl) {
    public enum Outcome { SUCCESS, FAILED, PARTIAL, UNKNOWN }
}
