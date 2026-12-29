package com.gustavogebhardt.atende.channel.internal;

import com.gustavogebhardt.atende.shared.Hashes;

public final class WhatsAppSignature {

    private WhatsAppSignature() {
    }

    public static boolean isValid(String appSecret, byte[] payload, String header) {
        if (appSecret == null || appSecret.isBlank() || header == null || !header.startsWith("sha256=")) {
            return false;
        }
        String expected = Hashes.hmacSha256Hex(appSecret, payload);
        String provided = header.substring("sha256=".length());
        return Hashes.constantTimeEquals(expected, provided);
    }
}
