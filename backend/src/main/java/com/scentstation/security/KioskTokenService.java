package com.scentstation.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

@Service
public class KioskTokenService {

    private static final long TOKEN_TTL_SECONDS = 86400;

    private final String secret;

    public KioskTokenService(
            @Value("${app.kiosk.token-secret:}") String secret) {
        this.secret = secret == null ? "" : secret;
    }

    public boolean verify(String token, Long orderId) {

        if (!isConfigured()
                || token == null
                || token.length() > 512
                || orderId == null
                || orderId <= 0) {
            return false;
        }

        String[] parts = token.split("\\.", -1);

        if (parts.length != 3
                || !parts[0].equals(orderId.toString())) {
            return false;
        }

        try {
            long expiresAt = Long.parseLong(parts[1]);

            if (Instant.now().getEpochSecond() >= expiresAt) {
                return false;
            }

            String payload = parts[0] + "." + parts[1];

            byte[] expected = sign(payload);
            byte[] actual = Base64.getUrlDecoder()
                    .decode(parts[2]);

            return MessageDigest.isEqual(expected, actual);

        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    public String issue(Long orderId) {

        if (!isConfigured()) {
            throw new IllegalStateException(
                    "Kiosk token secret is not configured");
        }

        if (orderId == null || orderId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid order ID");
        }

        long expiresAt = Instant.now().getEpochSecond()
                + TOKEN_TTL_SECONDS;

        String payload = orderId + "." + expiresAt;

        String signature = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(sign(payload));

        return payload + "." + signature;
    }

    private boolean isConfigured() {
        return secret.getBytes(StandardCharsets.UTF_8).length >= 32;
    }

    private byte[] sign(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            mac.init(new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"));

            return mac.doFinal(
                    value.getBytes(StandardCharsets.UTF_8));

        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Unable to sign kiosk token", ex);
        }
    }
}