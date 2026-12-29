package com.gustavogebhardt.atende.channel.internal;

import com.gustavogebhardt.atende.shared.OutboundMessenger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
@ConditionalOnProperty(name = "atende.whatsapp.enabled", havingValue = "true")
public class WhatsAppOutboundMessenger implements OutboundMessenger {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppOutboundMessenger.class);

    private final RestClient restClient;
    private final String phoneNumberId;

    public WhatsAppOutboundMessenger(
            RestClient.Builder builder,
            @Value("${atende.whatsapp.access-token}") String accessToken,
            @Value("${atende.whatsapp.phone-number-id}") String phoneNumberId,
            @Value("${atende.whatsapp.api-version:v21.0}") String apiVersion
    ) {
        this.phoneNumberId = phoneNumberId;
        this.restClient = builder
                .baseUrl("https://graph.facebook.com/" + apiVersion)
                .defaultHeader("Authorization", "Bearer " + accessToken)
                .build();
    }

    @Override
    public void sendText(String customerPhone, String body) {
        try {
            restClient.post()
                    .uri("/{phoneNumberId}/messages", phoneNumberId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "messaging_product", "whatsapp",
                            "to", customerPhone.replace("+", ""),
                            "type", "text",
                            "text", Map.of("body", body)
                    ))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("Failed to send WhatsApp message to {}: {}", customerPhone, ex.getMessage());
        }
    }
}
