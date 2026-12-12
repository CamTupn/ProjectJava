package com.scentstation.controller;

import com.scentstation.dto.response.PaymentResponse;
import com.scentstation.entity.PaymentStatus;
import com.scentstation.exception.ResourceNotFoundException;
import com.scentstation.security.KioskTokenService;
import com.scentstation.service.PaymentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class PaymentController {

    private final PaymentService paymentService;
    private final KioskTokenService kioskTokenService;
    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.core.env.Environment environment;

    public PaymentController(
            PaymentService paymentService,
            KioskTokenService kioskTokenService) {

        this.paymentService = paymentService;
        this.kioskTokenService = kioskTokenService;
    }

    @PostMapping("/kiosk/orders/{orderId}/payments")
    public ResponseEntity<PaymentResponse> createKioskPayment(
            @PathVariable Long orderId,
            @RequestHeader(
                    value = "X-Order-Token",
                    required = false
            ) String orderToken) {

        verifyKioskToken(orderToken, orderId);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(PaymentResponse.from(
                        paymentService.createPayment(orderId)));
    }

    private boolean demoEnabled() {
        return environment.acceptsProfiles(org.springframework.core.env.Profiles.of("demo"))
                && environment.getProperty("app.kiosk.demo-payment-enabled", Boolean.class, false);
    }

    @GetMapping("/kiosk/machines/{machineId}/demo-payment")
    public java.util.Map<String, Boolean> kioskDemoCapability(@PathVariable Long machineId) {
        return java.util.Map.of("enabled", demoEnabled() && machineId > 0
                && machineId.equals(environment.getProperty("app.kiosk.demo-machine-id", Long.class, 0L)));
    }

    @PostMapping("/kiosk/orders/{orderId}/demo-payment")
    public ResponseEntity<PaymentResponse> simulateKioskPayment(
            @PathVariable Long orderId,
            @RequestHeader(value = "X-Order-Token", required = false) String orderToken) {
        // Never accept a client-supplied machine or amount.
        verifyKioskToken(orderToken, orderId);
        if (!demoEnabled()) {
            throw new ResourceNotFoundException("Demo payment is disabled");
        }
        Long machine = environment.getProperty("app.kiosk.demo-machine-id", Long.class, 0L);
        if (machine <= 0) throw new ResourceNotFoundException("Demo machine is not configured");
        return ResponseEntity.ok(PaymentResponse.from(paymentService.simulateKioskPayment(orderId, machine)));
    }

    @GetMapping("/kiosk/orders/{orderId}/payments")
    public ResponseEntity<List<PaymentResponse>> getKioskPayments(
            @PathVariable Long orderId,
            @RequestHeader(
                    value = "X-Order-Token",
                    required = false
            ) String orderToken,
            @RequestParam(required = false) PaymentStatus status) {

        verifyKioskToken(orderToken, orderId);

        return ResponseEntity.ok(
                paymentService.findPaymentsForKiosk(orderId, status)
                        .stream()
                        .map(PaymentResponse::from)
                        .toList());
    }

    @GetMapping("/payments")
    @PreAuthorize("hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER')")
    public ResponseEntity<List<PaymentResponse>> getPayments(
            @RequestParam(required = false) Long orderId,
            @RequestParam(required = false) PaymentStatus status) {

        return ResponseEntity.ok(
                paymentService.findPayments(orderId, status)
                        .stream()
                        .map(PaymentResponse::from)
                        .toList());
    }

    @GetMapping("/payments/{id}")
    @PreAuthorize("hasAnyRole('PLATFORM_SUPER_ADMIN', 'BRAND_ADMIN', 'OPERATIONS_MANAGER')")
    public ResponseEntity<PaymentResponse> getPayment(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                PaymentResponse.from(
                        paymentService.getPayment(id)));
    }

    private void verifyKioskToken(String token, Long orderId) {

        if (!kioskTokenService.verify(token, orderId)) {
            throw new ResourceNotFoundException(
                    "Order not found");
        }
    }
}
