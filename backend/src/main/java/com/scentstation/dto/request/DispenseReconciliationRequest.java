package com.scentstation.dto.request;

import com.scentstation.entity.ReconciliationEvidenceType;
import com.scentstation.entity.ReconciliationReason;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/** Input contract only. REC-03 must verify the evidence, scope and state under lock. */
public record DispenseReconciliationRequest(
        @NotNull Outcome outcome,
        @NotNull @DecimalMin("0.000") @Digits(integer = 9, fraction = 3) BigDecimal actualVolumeMl,
        @NotNull ReconciliationReason reasonCode,
        @NotNull ReconciliationEvidenceType evidenceType,
        @NotNull @Positive Long evidenceId
) {
    public enum Outcome { SUCCESS, FAILED }
}
