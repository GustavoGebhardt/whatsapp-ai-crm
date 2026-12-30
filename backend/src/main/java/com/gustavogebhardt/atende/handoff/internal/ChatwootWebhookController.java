package com.gustavogebhardt.atende.handoff.internal;

import com.gustavogebhardt.atende.shared.ApiException;
import com.gustavogebhardt.atende.shared.Hashes;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api/webhooks/chatwoot")
public class ChatwootWebhookController {

    private final boolean enabled;
    private final String webhookSecret;

    public ChatwootWebhookController(
            @Value("${atende.chatwoot.enabled:false}") boolean enabled,
            @Value("${atende.chatwoot.webhook-secret:}") String webhookSecret
    ) {
        this.enabled = enabled;
        this.webhookSecret = webhookSecret;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> receive(
            @RequestBody byte[] rawBody,
            @RequestHeader(value = "X-Chatwoot-Timestamp", required = false) String timestamp,
            @RequestHeader(value = "X-Chatwoot-Signature", required = false) String signature
    ) {
        if (!enabled) {
            return ResponseEntity.ok(Map.of("status", "ignored", "mode", "simulated"));
        }
        if (!isSigned(rawBody, timestamp, signature)) {
            throw ApiException.unauthorized("Assinatura do webhook Chatwoot inválida.");
        }
        return ResponseEntity.ok(Map.of("status", "accepted"));
    }

    /** Chatwoot signs "timestamp.body". Without a configured secret nothing can be trusted. */
    private boolean isSigned(byte[] rawBody, String timestamp, String signature) {
        if (webhookSecret.isBlank() || timestamp == null || signature == null) {
            return false;
        }
        ByteArrayOutputStream signed = new ByteArrayOutputStream();
        signed.writeBytes((timestamp + ".").getBytes(StandardCharsets.UTF_8));
        signed.writeBytes(rawBody);
        return Hashes.constantTimeEquals(
                "sha256=" + Hashes.hmacSha256Hex(webhookSecret, signed.toByteArray()), signature);
    }
}
