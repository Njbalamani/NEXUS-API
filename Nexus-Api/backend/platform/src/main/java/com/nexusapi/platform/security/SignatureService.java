package com.nexusapi.platform.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Service
public class SignatureService {
    private final byte[] masterSecret;

    public SignatureService(@Value("${nexus.security.signing-secret}") String signingSecret) {
        this.masterSecret = signingSecret.getBytes(StandardCharsets.UTF_8);
    }

    public String deriveSigningSecret(UUID apiKeyId, String keyHash) {
        return Base64.getEncoder().encodeToString(hmac(masterSecret, apiKeyId + ":" + keyHash));
    }

    public String sign(String secret, String timestamp, String method, String path, byte[] body) {
        String canonical = timestamp + "\n" + method.toUpperCase() + "\n" + path + "\n" +
                Base64.getEncoder().encodeToString(body == null ? new byte[0] : body);
        return "sha256=" + hex(hmac(secret.getBytes(StandardCharsets.UTF_8), canonical));
    }

    public boolean verify(String secret, String signature, String timestamp, String method, String path, byte[] body, long maxSkewSeconds) {
        if (signature == null || timestamp == null) return false;
        try {
            long supplied = Long.parseLong(timestamp);
            if (Math.abs(Instant.now().getEpochSecond() - supplied) > maxSkewSeconds) return false;
            String expected = sign(secret, timestamp, method, path, body);
            return constantTimeEquals(expected, signature);
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a.length() != b.length()) return false;
        int result = 0;
        for (int i = 0; i < a.length(); i++) result |= a.charAt(i) ^ b.charAt(i);
        return result == 0;
    }

    private static byte[] hmac(byte[] key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("HMAC failure", e);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}
