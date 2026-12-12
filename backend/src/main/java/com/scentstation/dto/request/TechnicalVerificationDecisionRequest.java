package com.scentstation.dto.request;

import jakarta.validation.constraints.NotNull;

/** The outcome and volume are read from the stored report, never from this request. */
public record TechnicalVerificationDecisionRequest(@NotNull Decision decision, RejectionReason rejectionReason) {
    public enum Decision { APPROVE, REJECT }
    public enum RejectionReason { INSUFFICIENT_EVIDENCE, CONFLICTING_EVIDENCE, INCORRECT_REPORT, FURTHER_INVESTIGATION_REQUIRED }
}
