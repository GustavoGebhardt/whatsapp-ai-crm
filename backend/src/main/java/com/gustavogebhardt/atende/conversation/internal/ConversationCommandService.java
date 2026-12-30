package com.gustavogebhardt.atende.conversation.internal;

import com.gustavogebhardt.atende.conversation.ConversationQueryService.ConversationDetail;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.UUID;

/**
 * Actions a person takes on a conversation. Each one locks the conversation row. Calls to the
 * CRM and to WhatsApp happen after the transaction commits.
 */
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
    private final TransactionTemplate transactions;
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
            TransactionTemplate transactions,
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
        this.transactions = transactions;
        this.demoLocale = DemoLocale.normalize(demoLocale);
    }

    @Transactional
    public ConversationDetail open(UUID id) {
        conversations.markRead(id);
        return queryService.get(id);
    }

    public ConversationDetail takeover(UUID id, String locale) {
        UserAccount agent = currentUser.require();
        boolean english = isEnglish(locale);
        HandoffCommand handoff = transactions.execute(tx -> {
            ConversationEntity conversation = lockActive(id);
            HandoffCommand command = assignTo(conversation, agent, english);
            conversation.setUnreadCount(0);
            saveSystemMessage(id, agent, english
                    ? agent.displayName() + " took over the conversation. The AI was paused."
                    : agent.displayName() + " assumiu o atendimento. A IA foi pausada.");
            return command;
        });
        requestIfPresent(handoff);
        return queryService.get(id);
    }

    public ConversationDetail assign(UUID id, UUID agentId) {
        UserAccount agent = users.listActive().stream()
                .filter(user -> user.id().equals(agentId))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Atendente não encontrado."));
        HandoffCommand handoff = transactions.execute(
                tx -> assignTo(lockActive(id), agent, isEnglish(null)));
        requestIfPresent(handoff);
        return queryService.get(id);
    }

    @Transactional
    public ConversationDetail release(UUID id, String locale) {
        UserAccount agent = currentUser.require();
        ConversationEntity conversation = lockActive(id);
        conversation.setAiPaused(false);
        conversation.setAssignedAgentId(null);
        conversation.setStatus(ConversationStatus.OPEN);
        // Otherwise an exhausted turn limit would send the next message straight back to a person.
        conversation.setAiTurnCount(0);
        conversation.setUpdatedAt(Time.now());
        leadService.markReturnedToAi(id);
        saveSystemMessage(id, agent, isEnglish(locale)
                ? "Conversation returned to the AI."
                : "Atendimento devolvido para a IA.");
        return queryService.get(id);
    }

    public ConversationDetail reply(UUID id, String body) {
        UserAccount agent = currentUser.require();
        String text = body.trim();
        String customerPhone = transactions.execute(tx -> {
            ConversationEntity conversation = lock(id);
            if (conversation.getStatus() != ConversationStatus.ASSIGNED) {
                throw ApiException.conflict("Assuma a conversa antes de responder.");
            }
            Instant now = Time.now();
            messages.save(new MessageEntity(
                    UUID.randomUUID(), id, "OUT", "AGENT", agent.id(), text, null, now));
            conversation.recordMessage(text, now);
            conversation.setUnreadCount(0);
            return conversation.getCustomerPhone();
        });
        outboundMessenger.sendText(customerPhone, text);
        return queryService.get(id);
    }

    @Transactional
    public ConversationDetail resolve(UUID id) {
        ConversationEntity conversation = lock(id);
        conversation.setStatus(ConversationStatus.RESOLVED);
        conversation.setAiPaused(true);
        conversation.setUpdatedAt(Time.now());
        return queryService.get(id);
    }

    /** Undoes {@link #resolve}, unless the customer has already started another conversation. */
    public ConversationDetail reopen(UUID id) {
        UserAccount agent = currentUser.require();
        try {
            transactions.executeWithoutResult(tx -> {
                ConversationEntity conversation = lock(id);
                if (conversation.getStatus() != ConversationStatus.RESOLVED) {
                    throw ApiException.conflict("Esta conversa já está aberta.");
                }
                if (conversations.findOpenByPhoneForUpdate(conversation.getCustomerPhone()).isPresent()) {
                    throw anotherIsOpen();
                }
                assignTo(conversation, agent, false);
            });
        } catch (DataIntegrityViolationException ex) {
            // The customer wrote in between: only one conversation per phone may be open.
            throw anotherIsOpen();
        }
        return queryService.get(id);
    }

    private static ApiException anotherIsOpen() {
        return ApiException.conflict("Este cliente já tem outra conversa aberta.");
    }

    /** Returns the handoff to request, or null when the conversation was already with people. */
    private HandoffCommand assignTo(ConversationEntity conversation, UserAccount agent, boolean english) {
        UUID id = conversation.getId();
        boolean leavingAi = conversation.getStatus() == ConversationStatus.OPEN;
        conversation.setAiPaused(true);
        conversation.setAssignedAgentId(agent.id());
        conversation.setStatus(ConversationStatus.ASSIGNED);
        conversation.setUpdatedAt(Time.now());
        if (!leavingAi) {
            return null;
        }
        leadService.markHandoff(id);
        if (handoffService.countByConversation(id) > 0) {
            return null;
        }
        return new HandoffCommand(
                id,
                conversation.getCustomerName(),
                conversation.getCustomerPhone(),
                "MANUAL",
                (english ? "Taken over by " : "Assumido por ") + agent.displayName()
        );
    }

    private void requestIfPresent(HandoffCommand handoff) {
        if (handoff != null) {
            handoffService.requestHandoff(handoff);
        }
    }

    private void saveSystemMessage(UUID conversationId, UserAccount agent, String body) {
        messages.save(new MessageEntity(
                UUID.randomUUID(), conversationId, "OUT", "SYSTEM", agent.id(), body, null, Time.now()));
    }

    private boolean isEnglish(String locale) {
        return DemoLocale.english(DemoLocale.firstPresent(locale, demoLocale));
    }

    private ConversationEntity lock(UUID id) {
        return conversations.findByIdForUpdate(id)
                .orElseThrow(() -> ApiException.notFound("Conversa não encontrada."));
    }

    /** A resolved conversation accepts only {@link #reopen}; the customer's next message opens a new one. */
    private ConversationEntity lockActive(UUID id) {
        ConversationEntity conversation = lock(id);
        if (conversation.getStatus() == ConversationStatus.RESOLVED) {
            throw ApiException.conflict("Esta conversa já foi encerrada.");
        }
        return conversation;
    }
}
