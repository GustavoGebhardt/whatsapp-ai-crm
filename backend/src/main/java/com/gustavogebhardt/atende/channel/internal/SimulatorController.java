package com.gustavogebhardt.atende.channel.internal;

import com.gustavogebhardt.atende.conversation.ConversationQueryService;
import com.gustavogebhardt.atende.conversation.InboundMessage;
import com.gustavogebhardt.atende.conversation.InboxResult;
import com.gustavogebhardt.atende.conversation.InboxService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public on purpose, so a visitor can play the customer. It exists only while the simulator is the
 * active channel: with real customers it would expose their threads by phone number.
 */
@RestController
@ConditionalOnProperty(name = "atende.whatsapp.enabled", havingValue = "false", matchIfMissing = true)
@RequestMapping("/api/simulator")
public class SimulatorController {

    private final InboxService inboxService;
    private final ConversationQueryService conversationQueryService;

    public SimulatorController(InboxService inboxService, ConversationQueryService conversationQueryService) {
        this.inboxService = inboxService;
        this.conversationQueryService = conversationQueryService;
    }

    @PostMapping("/messages")
    public SimulatorReply send(
            @Valid @RequestBody SimulatorMessageRequest request,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage
    ) {
        InboxResult result = inboxService.receive(new InboundMessage(
                "simulator",
                request.phone(),
                request.name(),
                request.body(),
                request.clientMessageId(),
                Boolean.TRUE.equals(request.forceAiFailure()),
                firstLocale(request.locale(), acceptLanguage)
        ));
        return new SimulatorReply(result.conversationId(), result.duplicate(), result.reply());
    }

    @GetMapping("/thread")
    public ConversationQueryService.ConversationDetail thread(@RequestParam String phone) {
        String normalized = phone.replaceAll("[^0-9+]", "");
        return conversationQueryService.findOpenByPhone(normalized).orElse(null);
    }

    public record SimulatorMessageRequest(
            @NotBlank @Size(max = 20) String phone,
            @Size(max = 120) String name,
            @NotBlank @Size(max = 4000) String body,
            @Size(max = 80) String clientMessageId,
            Boolean forceAiFailure,
            @Size(max = 16) String locale
    ) {
    }

    private static String firstLocale(String requestLocale, String acceptLanguage) {
        if (requestLocale != null && !requestLocale.isBlank()) {
            return requestLocale;
        }
        return acceptLanguage;
    }

    public record SimulatorReply(java.util.UUID conversationId, boolean duplicate, String reply) {
    }
}
