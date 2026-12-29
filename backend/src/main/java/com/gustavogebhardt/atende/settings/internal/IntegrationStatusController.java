package com.gustavogebhardt.atende.settings.internal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/integrations")
public class IntegrationStatusController {

    private final String aiProvider;
    private final boolean whatsappEnabled;
    private final boolean chatwootEnabled;

    public IntegrationStatusController(
            @Value("${atende.ai.provider:demo}") String aiProvider,
            @Value("${atende.whatsapp.enabled:false}") boolean whatsappEnabled,
            @Value("${atende.chatwoot.enabled:false}") boolean chatwootEnabled
    ) {
        this.aiProvider = aiProvider;
        this.whatsappEnabled = whatsappEnabled;
        this.chatwootEnabled = chatwootEnabled;
    }

    @GetMapping
    public IntegrationStatus status() {
        return new IntegrationStatus(
                whatsappEnabled ? "whatsapp-cloud" : "simulator",
                "openai".equalsIgnoreCase(aiProvider) ? "openai-compatible" : "demo",
                chatwootEnabled ? "chatwoot" : "simulated"
        );
    }

    public record IntegrationStatus(String channel, String ai, String crm) {
    }
}
