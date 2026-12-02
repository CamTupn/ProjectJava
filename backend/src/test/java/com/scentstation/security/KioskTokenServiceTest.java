package com.scentstation.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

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
}