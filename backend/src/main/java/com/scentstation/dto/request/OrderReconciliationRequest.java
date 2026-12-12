package com.scentstation.dto.request;

import com.scentstation.entity.ReconciliationEvidenceType;
import com.scentstation.entity.ReconciliationReason;
import jakarta.validation.constraints.*;

/** Evidence for a review; the service must derive the order status, never trust a client status. */
public record OrderReconciliationRequest(
        @NotNull ReconciliationReason reasonCode,
        @NotNull ReconciliationEvidenceType evidenceType,
        @NotNull @Positive Long evidenceId
) {}
