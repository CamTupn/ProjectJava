package com.scentstation.payment;

import com.scentstation.contract.PaymentNotice;
import com.scentstation.dto.request.MockPaymentCallbackRequest;
import com.scentstation.entity.PaymentStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Locale;

@Component
public class MockPaymentProvider implements PaymentProvider {

    @Override
    public String name() {
        return "MOCK";
    }

    @Override
    public PaymentNotice verify(
            MockPaymentCallbackRequest request) {

        if (request == null
                || request.providerReference() == null
                || request.providerReference().isBlank()
                || request.orderId() == null
                || request.orderId() <= 0
                || request.amount() == null
                || request.amount().signum() < 0
                || request.currency() == null
                || request.currency().isBlank()
                || request.status() == null) {
            throw new IllegalArgumentException(
                    "Invalid mock payment callback");
        }

        PaymentStatus status;

        try {
            status = PaymentStatus.valueOf(
                    request.status().trim()
                            .toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Unsupported payment status", ex);
        }

        if (status != PaymentStatus.SUCCESS
                && status != PaymentStatus.FAILED) {
            throw new IllegalArgumentException(
                    "Mock callback must be SUCCESS or FAILED");
        }

        if (status == PaymentStatus.SUCCESS
                && (request.gatewayTransactionId() == null
                || request.gatewayTransactionId().isBlank())) {
            throw new IllegalArgumentException(
                    "Gateway transaction ID is required");
        }

        return new PaymentNotice(
                request.providerReference(),
                request.orderId(),
                request.amount(),
                request.currency(),
                status,
                request.gatewayTransactionId(),
                status == PaymentStatus.SUCCESS
                        ? LocalDateTime.now(ZoneOffset.UTC)
                        : null,
                null,
                false
        );
    }
}