package com.nexusapi.platform.security;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignatureServiceTest {
    private final SignatureService service = new SignatureService("test-signing-secret-at-least-32-bytes");

    @Test
    void verifiesSignatureWithFreshTimestamp() {
        String secret = "client-secret";
        String timestamp = String.valueOf(Instant.now().getEpochSecond());
        String signature = service.sign(secret, timestamp, "post", "/gateway/orders", "{\"id\":1}".getBytes(StandardCharsets.UTF_8));
        assertTrue(service.verify(secret, signature, timestamp, "POST", "/gateway/orders", "{\"id\":1}".getBytes(StandardCharsets.UTF_8), 300));
    }

    @Test
    void rejectsTamperedBody() {
        String secret = "client-secret";
        String timestamp = String.valueOf(Instant.now().getEpochSecond());
        String signature = service.sign(secret, timestamp, "GET", "/gateway/orders", new byte[0]);
        assertFalse(service.verify(secret, signature, timestamp, "GET", "/gateway/orders", "tampered".getBytes(StandardCharsets.UTF_8), 300));
    }

    @Test
    void rejectsExpiredTimestamp() {
        String secret = "client-secret";
        String timestamp = String.valueOf(Instant.now().getEpochSecond() - 1000);
        String signature = service.sign(secret, timestamp, "GET", "/gateway/orders", new byte[0]);
        assertFalse(service.verify(secret, signature, timestamp, "GET", "/gateway/orders", new byte[0], 300));
    }

    @Test
    void derivesStableSigningSecret() {
        UUID keyId = UUID.randomUUID();
        String first = service.deriveSigningSecret(keyId, "hash");
        String second = service.deriveSigningSecret(keyId, "hash");
        assertTrue(first.equals(second));
    }
}
