package com.gustavogebhardt.atende.channel;

import com.gustavogebhardt.atende.channel.internal.WhatsAppSignature;
import com.gustavogebhardt.atende.shared.Hashes;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class WhatsAppSignatureTest {

    @Test
    void acceptsValidSignatureAndRejectsTampering() {
        byte[] payload = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
        String secret = "app-secret";
        String header = "sha256=" + Hashes.hmacSha256Hex(secret, payload);

        assertThat(WhatsAppSignature.isValid(secret, payload, header)).isTrue();
        assertThat(WhatsAppSignature.isValid(secret, "{\"ok\":false}".getBytes(StandardCharsets.UTF_8), header)).isFalse();
        assertThat(WhatsAppSignature.isValid(secret, payload, "sha256=deadbeef")).isFalse();
    }
}
