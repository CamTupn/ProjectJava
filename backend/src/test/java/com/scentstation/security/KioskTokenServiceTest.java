package com.scentstation.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Instant;
import java.util.Base64;
import java.nio.charset.StandardCharsets;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

class KioskTokenServiceTest {

    private final KioskTokenService service =
            new KioskTokenService(
                    "unit-test-only-secret-0123456789abcdef");

    @Test
    void acceptsTokenIssuedForSameOrder() {
        String token = service.issue(10L);

        assertTrue(service.verify(token, 10L));
    }

    @Test
    void rejectsTokenForAnotherOrderOrTamperedToken() {
        String token = service.issue(10L);

        assertFalse(service.verify(token, 11L));
        assertFalse(service.verify(token + "x", 10L));
    }

    @Test
    void rejectsMissingToken() {
        assertFalse(service.verify(null, 10L));
        assertFalse(service.verify("", 10L));
    }

    @Test
    void rejectsMissingSecret() {
        KioskTokenService unconfigured =
                new KioskTokenService("");

        assertFalse(unconfigured.verify(
                service.issue(10L), 10L));

        assertThrows(
                IllegalStateException.class,
                () -> unconfigured.issue(10L));
    }

    @Test
    void rejectsModifiedExpiration() {
        String token = service.issue(10L);
        String[] parts = token.split("\\.");

        String modified = parts[0]
                + ".9999999999."
                + parts[2];

        assertFalse(service.verify(modified, 10L));
    }

    @Test
    void rejectsInvalidOrderId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.issue(0L));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.issue(null));
    }


    // =====================================================
    // KIOSK TOKEN SECURITY HARDENING
    // =====================================================

    @Test
    void rejectsExpiredTokenWithValidSignature()
            throws Exception {

        String token = createSignedToken(
                10L,
                Instant.now().getEpochSecond() - 60);

        assertFalse(service.verify(token, 10L));
    }

    @Test
    void acceptsUnexpiredTokenWithValidSignature()
            throws Exception {

        String token = createSignedToken(
                10L,
                Instant.now().getEpochSecond() + 600);

        assertTrue(service.verify(token, 10L));
    }

    @Test
    void rejectsTokenSignedWithDifferentSecret() {

        KioskTokenService anotherService = new KioskTokenService(
                "another-unit-test-secret-0123456789");

        String token = anotherService.issue(10L);

        assertFalse(service.verify(token, 10L));
    }

    @Test
    void rejectsShortSecret() {

        KioskTokenService weakService = new KioskTokenService("short-secret");

        assertThrows(
                IllegalStateException.class,
                () -> weakService.issue(10L));

        assertFalse(
                weakService.verify(service.issue(10L), 10L));
    }

    @Test
    void rejectsMalformedTokens() {

        assertFalse(service.verify("invalid-token", 10L));

        assertFalse(service.verify("10.invalid.signature", 10L));

        assertFalse(service.verify("10.9999999999.!", 10L));

        assertFalse(service.verify("10.9999999999.a.b", 10L));
    }

    @Test
    void rejectsOversizedToken() {

        String token = "a".repeat(513);

        assertFalse(service.verify(token, 10L));
    }

    @Test
    void rejectsInvalidOrderIdDuringVerification() {

        String token = service.issue(10L);

        assertFalse(service.verify(token, null));

        assertFalse(service.verify(token, 0L));

        assertFalse(service.verify(token, -1L));
    }

    // =====================================================
    // TOKEN TEST HELPER
    // =====================================================

    private String createSignedToken(
            Long orderId,
            long expiresAt) throws Exception {

        String secret = "unit-test-only-secret-0123456789abcdef";

        String payload = orderId + "." + expiresAt;

        Mac mac = Mac.getInstance("HmacSHA256");

        mac.init(new SecretKeySpec(
                secret.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256"));

        byte[] signature = mac.doFinal(
                payload.getBytes(StandardCharsets.UTF_8));

        return payload + "."
                + Base64.getUrlEncoder()
                        .withoutPadding()
                        .encodeToString(signature);
    }
}