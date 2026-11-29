package com.nexusapi.platform.crypto;

import java.security.SecureRandom;
import java.util.Base64;

public final class KeyUtil {
    private static final SecureRandom RANDOM = new SecureRandom();

    private KeyUtil() {}

    public static String generateApiKey() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return "nx_live_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String generateOpaqueToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String sha256Hex(String value) {
        try {
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String prefix(String key, int length) {
        return key.length() <= length ? key : key.substring(0, length);
    }

    public static String lastFour(String key) {
        return key.length() <= 4 ? key : key.substring(key.length() - 4);
    }
}
