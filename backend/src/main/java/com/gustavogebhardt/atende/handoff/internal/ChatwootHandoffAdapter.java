package com.gustavogebhardt.atende.handoff.internal;

import com.gustavogebhardt.atende.handoff.CrmHandoffPort;
import com.gustavogebhardt.atende.handoff.HandoffCommand;
import com.gustavogebhardt.atende.handoff.HandoffResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
@ConditionalOnProperty(name = "atende.chatwoot.enabled", havingValue = "true")
public class ChatwootHandoffAdapter implements CrmHandoffPort {

    private static final Logger log = LoggerFactory.getLogger(ChatwootHandoffAdapter.class);

    private final RestClient restClient;
    private final String accountId;
    private final String inboxId;

    public ChatwootHandoffAdapter(
            RestClient.Builder restClientBuilder,
            @Value("${atende.chatwoot.base-url}") String baseUrl,
            @Value("${atende.chatwoot.api-token}") String apiToken,
            @Value("${atende.chatwoot.account-id}") String accountId,
            @Value("${atende.chatwoot.inbox-id}") String inboxId
    ) {
        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .defaultHeader("api_access_token", apiToken)
                .build();
        this.accountId = accountId;
        this.inboxId = inboxId;
    }

    @Override
    public HandoffResult handoff(HandoffCommand command) {
        try {
            Map<?, ?> contact = restClient.post()
                    .uri("/api/v1/accounts/{accountId}/contacts", accountId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "inbox_id", inboxId,
                            "name", command.customerName() == null ? command.customerPhone() : command.customerName(),
                            "phone_number", command.customerPhone()
                    ))
                    .retrieve()
                    .body(Map.class);

            Object contactId = contact == null ? null : contact.get("id");
            Map<?, ?> conversation = restClient.post()
                    .uri("/api/v1/accounts/{accountId}/conversations", accountId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "inbox_id", inboxId,
                            "contact_id", contactId == null ? "" : contactId,
                            "status", "open",
                            "additional_attributes", Map.of(
                                    "atende_conversation_id", command.conversationId().toString(),
                                    "reason", command.reason(),
                                    "summary", command.summary() == null ? "" : command.summary()
                            )
                    ))
                    .retrieve()
                    .body(Map.class);

            String externalRef = conversation == null || conversation.get("id") == null
                    ? "chatwoot-unknown"
                    : String.valueOf(conversation.get("id"));
            return new HandoffResult("chatwoot", externalRef);
        } catch (Exception ex) {
            log.warn("Chatwoot handoff failed, keeping local handoff: {}", ex.getMessage());
            return new HandoffResult("chatwoot-degraded", "local-" + command.conversationId());
        }
    }
}
