package com.gustavogebhardt.atende.channel.internal;

import com.gustavogebhardt.atende.conversation.InboundMessage;
import com.gustavogebhardt.atende.conversation.InboxService;
import com.gustavogebhardt.atende.shared.ApiException;
import com.gustavogebhardt.atende.shared.Hashes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api/webhooks/whatsapp")
public class WhatsAppWebhookController {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppWebhookController.class);

    private final boolean enabled;
    private final String verifyToken;
    private final String appSecret;
    private final InboxService inboxService;
    private final JsonMapper jsonMapper;

    public WhatsAppWebhookController(
            @Value("${atende.whatsapp.enabled:false}") boolean enabled,
            @Value("${atende.whatsapp.verify-token:}") String verifyToken,
            @Value("${atende.whatsapp.app-secret:}") String appSecret,
            InboxService inboxService,
            JsonMapper jsonMapper
    ) {
        this.enabled = enabled;
        this.verifyToken = verifyToken;
        this.appSecret = appSecret;
        this.inboxService = inboxService;
        this.jsonMapper = jsonMapper;
    }

    @GetMapping
    public ResponseEntity<String> verify(
            @RequestParam(name = "hub.mode", required = false) String mode,
            @RequestParam(name = "hub.verify_token", required = false) String token,
            @RequestParam(name = "hub.challenge", required = false) String challenge
    ) {
        if (!enabled) {
            throw ApiException.badRequest("WhatsApp Cloud API não está ativada neste ambiente.");
        }
        if ("subscribe".equals(mode) && !verifyToken.isBlank()
                && Hashes.constantTimeEquals(verifyToken, token) && challenge != null) {
            // Plain text, so a browser never renders the echoed value as HTML.
            return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN).body(challenge);
        }
        throw ApiException.forbidden("Falha na verificação do webhook.");
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> receive(
            @RequestBody byte[] rawBody,
            @RequestHeader(value = "X-Hub-Signature-256", required = false) String signature
    ) {
        if (!enabled) {
            throw ApiException.badRequest("WhatsApp Cloud API não está ativada neste ambiente.");
        }
        if (!WhatsAppSignature.isValid(appSecret, rawBody, signature)) {
            throw ApiException.unauthorized("Assinatura do webhook inválida.");
        }
        JsonNode root = jsonMapper.readTree(new String(rawBody, StandardCharsets.UTF_8));
        JsonNode entries = root.path("entry");
        if (entries.isArray()) {
            for (JsonNode entry : entries) {
                JsonNode changes = entry.path("changes");
                if (!changes.isArray()) {
                    continue;
                }
                for (JsonNode change : changes) {
                    ingestValue(change.path("value"));
                }
            }
        }
        return ResponseEntity.ok(Map.of("status", "accepted"));
    }

    private void ingestValue(JsonNode value) {
        String profileName = null;
        JsonNode contacts = value.path("contacts");
        if (contacts.isArray() && !contacts.isEmpty()) {
            profileName = contacts.get(0).path("profile").path("name").asString(null);
        }
        JsonNode messages = value.path("messages");
        if (!messages.isArray()) {
            return;
        }
        for (JsonNode message : messages) {
            if (!"text".equals(message.path("type").asString(""))) {
                continue;
            }
            String from = message.path("from").asString(null);
            String id = message.path("id").asString(null);
            String body = message.path("text").path("body").asString("");
            if (from == null || body.isBlank()) {
                continue;
            }
            try {
                inboxService.receive(new InboundMessage("whatsapp", from, profileName, body, id, false));
            } catch (ApiException ex) {
                // A message we will never accept must not make Meta redeliver the whole batch.
                log.warn("Skipping WhatsApp message {}: {}", id, ex.getMessage());
            }
        }
    }
}
