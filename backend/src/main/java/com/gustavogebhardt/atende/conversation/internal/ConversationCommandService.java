package com.gustavogebhardt.atende.conversation.internal;

import com.gustavogebhardt.atende.conversation.ConversationQueryService;
import com.gustavogebhardt.atende.conversation.ConversationStatus;
import com.gustavogebhardt.atende.crm.LeadService;
import com.gustavogebhardt.atende.handoff.HandoffCommand;
import com.gustavogebhardt.atende.handoff.HandoffService;
import com.gustavogebhardt.atende.identity.CurrentUser;
import com.gustavogebhardt.atende.identity.UserAccount;
import com.gustavogebhardt.atende.identity.UserDirectory;
import com.gustavogebhardt.atende.shared.ApiException;
import com.gustavogebhardt.atende.shared.DemoLocale;
import com.gustavogebhardt.atende.shared.OutboundMessenger;
import com.gustavogebhardt.atende.shared.Time;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class ConversationCommandService {

    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final CurrentUser currentUser;
    private final UserDirectory users;
    private final OutboundMessenger outboundMessenger;
    private final HandoffService handoffService;
    private final LeadService leadService;
    private final JpaConversationQueryService queryService;
    private final String demoLocale;

    public ConversationCommandService(
            ConversationRepository conversations,
            MessageRepository messages,
            CurrentUser currentUser,
            UserDirectory users,
            OutboundMessenger outboundMessenger,
            HandoffService handoffService,
            LeadService leadService,
            JpaConversationQueryService queryService,
            @Value("${atende.demo.locale:pt-BR}") String demoLocale
    ) {
        this.conversations = conversations;
        this.messages = messages;
        this.currentUser = currentUser;
        this.users = users;
        this.outboundMessenger = outboundMessenger;
        this.handoffService = handoffService;
        this.leadService = leadService;
        this.queryService = queryService;
        this.demoLocale = DemoLocale.normalize(demoLocale);
    }

    @Transactional
    public ConversationQueryService.ConversationDetail takeover(UUID id) {
        return takeover(id, demoLocale);
    }

    @Transactional
    public ConversationQueryService.ConversationDetail takeover(UUID id, String locale) {
        UserAccount agent = currentUser.require();
        ConversationEntity conversation = require(id);
        conversation.setAiPaused(true);
        conversation.setAssignedAgentId(agent.id());
        conversation.setStatus(ConversationStatus.ASSIGNED);
        conversation.setUnreadCount(0);
        conversation.setUpdatedAt(Time.now());
        if (handoffService.countByConversation(id) == 0) {
            handoffService.requestHandoff(new HandoffCommand(
                    conversation.getId(),
                    conversation.getCustomerName(),
                    conversation.getCustomerPhone(),
                    "MANUAL",
                    DemoLocale.english(DemoLocale.firstPresent(locale, demoLocale))
                            ? "Taken over by " + agent.displayName()
                            : "Assumido por " + agent.displayName()
            ));
            leadService.markHandoff(conversation.getId());
        }
        messages.save(new MessageEntity(
                UUID.randomUUID(),
                conversation.getId(),
                "OUT",
                "SYSTEM",
                agent.id(),
                DemoLocale.english(DemoLocale.firstPresent(locale, demoLocale))
                        ? agent.displayName() + " took over the conversation. The AI was paused."
                        : agent.displayName() + " assumiu o atendimento. A IA foi pausada.",
                null,
                Time.now()
        ));
        return queryService.get(id);
    }

    @Transactional
    public ConversationQueryService.ConversationDetail release(UUID id) {
        return release(id, demoLocale);
    }

    @Transactional
    public ConversationQueryService.ConversationDetail release(UUID id, String locale) {
        ConversationEntity conversation = require(id);
        conversation.setAiPaused(false);
        conversation.setAssignedAgentId(null);
        conversation.setStatus(ConversationStatus.OPEN);
        conversation.setUpdatedAt(Time.now());
        messages.save(new MessageEntity(
                UUID.randomUUID(),
                conversation.getId(),
                "OUT",
                "SYSTEM",
                currentUser.require().id(),
                DemoLocale.english(DemoLocale.firstPresent(locale, demoLocale))
                        ? "Conversation returned to the AI."
                        : "Atendimento devolvido para a IA.",
                null,
                Time.now()
        ));
        return queryService.get(id);
    }

    @Transactional
    public ConversationQueryService.ConversationDetail assign(UUID id, UUID agentId) {
        users.findById(agentId).orElseThrow(() -> ApiException.notFound("Atendente não encontrado."));
        ConversationEntity conversation = require(id);
        conversation.setAssignedAgentId(agentId);
        conversation.setAiPaused(true);
        conversation.setStatus(ConversationStatus.ASSIGNED);
        conversation.setUpdatedAt(Time.now());
        return queryService.get(id);
    }

    @Transactional
    public ConversationQueryService.ConversationDetail reply(UUID id, String body) {
        if (body == null || body.isBlank()) {
            throw ApiException.badRequest("A mensagem não pode estar vazia.");
        }
        UserAccount agent = currentUser.require();
        ConversationEntity conversation = require(id);
        if (conversation.getStatus() != ConversationStatus.ASSIGNED) {
            throw ApiException.conflict("Assuma a conversa antes de responder.");
        }
        Instant now = Time.now();
        messages.save(new MessageEntity(
                UUID.randomUUID(),
                conversation.getId(),
                "OUT",
                "AGENT",
                agent.id(),
                body.trim(),
                null,
                now
        ));
        conversation.setLastMessageAt(now);
        conversation.setLastMessagePreview(body.trim());
        conversation.setUpdatedAt(now);
        conversation.setUnreadCount(0);
        outboundMessenger.sendText(conversation.getCustomerPhone(), body.trim());
        return queryService.get(id);
    }

    @Transactional
    public ConversationQueryService.ConversationDetail resolve(UUID id) {
        ConversationEntity conversation = require(id);
        conversation.setStatus(ConversationStatus.RESOLVED);
        conversation.setAiPaused(true);
        conversation.setUpdatedAt(Time.now());
        return queryService.get(id);
    }

    @Transactional
    public ConversationQueryService.ConversationDetail markRead(UUID id) {
        ConversationEntity conversation = require(id);
        conversation.setUnreadCount(0);
        return queryService.get(id);
    }

    private ConversationEntity require(UUID id) {
        return conversations.findById(id)
                .orElseThrow(() -> ApiException.notFound("Conversa não encontrada."));
    }
}
