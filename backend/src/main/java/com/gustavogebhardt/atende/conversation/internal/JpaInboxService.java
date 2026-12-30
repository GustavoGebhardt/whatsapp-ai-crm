package com.gustavogebhardt.atende.conversation.internal;

import com.gustavogebhardt.atende.agent.QualificationAgent;
import com.gustavogebhardt.atende.agent.QualificationRequest;
import com.gustavogebhardt.atende.agent.QualificationResult;
import com.gustavogebhardt.atende.conversation.InboundMessage;
import com.gustavogebhardt.atende.conversation.InboxResult;
import com.gustavogebhardt.atende.conversation.InboxService;
import com.gustavogebhardt.atende.crm.LeadService;
import com.gustavogebhardt.atende.crm.LeadView;
import com.gustavogebhardt.atende.handoff.HandoffCommand;
import com.gustavogebhardt.atende.handoff.HandoffService;
import com.gustavogebhardt.atende.settings.AgentSettings;
import com.gustavogebhardt.atende.settings.AgentSettingsService;
import com.gustavogebhardt.atende.shared.ApiException;
import com.gustavogebhardt.atende.shared.DemoLocale;
import com.gustavogebhardt.atende.shared.Hashes;
import com.gustavogebhardt.atende.shared.OutboundMessenger;
import com.gustavogebhardt.atende.shared.Time;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Receives a customer message in three steps: store it, ask the AI, apply the answer.
 * The AI, WhatsApp, and CRM calls run between or after the two short transactions, so a slow
 * provider never holds a database connection or a row lock.
 */
@Service
public class JpaInboxService implements InboxService {

    /** WhatsApp's own limit for a text message. */
    private static final int MAX_BODY_LENGTH = 4096;

    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final WebhookReceiptRepository receipts;
    private final QualificationAttemptRepository attempts;
    private final ResponseTimingRepository timings;
    private final QualificationAgent qualificationAgent;
    private final LeadService leadService;
    private final HandoffService handoffService;
    private final AgentSettingsService settingsService;
    private final OutboundMessenger outboundMessenger;
    private final TransactionTemplate transactions;
    private final String demoLocale;

    public JpaInboxService(
            ConversationRepository conversations,
            MessageRepository messages,
            WebhookReceiptRepository receipts,
            QualificationAttemptRepository attempts,
            ResponseTimingRepository timings,
            QualificationAgent qualificationAgent,
            LeadService leadService,
            HandoffService handoffService,
            AgentSettingsService settingsService,
            OutboundMessenger outboundMessenger,
            TransactionTemplate transactions,
            @Value("${atende.demo.locale:pt-BR}") String demoLocale
    ) {
        this.conversations = conversations;
        this.messages = messages;
        this.receipts = receipts;
        this.attempts = attempts;
        this.timings = timings;
        this.qualificationAgent = qualificationAgent;
        this.leadService = leadService;
        this.handoffService = handoffService;
        this.settingsService = settingsService;
        this.outboundMessenger = outboundMessenger;
        this.transactions = transactions;
        this.demoLocale = DemoLocale.normalize(demoLocale);
    }

    @Override
    public InboxResult receive(InboundMessage inbound) {
        String phone = normalizePhone(inbound.customerPhone());
        String body = requireBody(inbound.body());

        StoredMessage stored = transactions.execute(tx -> store(inbound, phone, body));
        if (stored.aiRequest() == null) {
            return new InboxResult(stored.conversationId(), stored.duplicate(), null);
        }

        long started = System.nanoTime();
        QualificationResult qualification = qualificationAgent.qualify(stored.aiRequest());
        int latencyMs = (int) Duration.ofNanos(System.nanoTime() - started).toMillis();

        AiTurn turn = transactions.execute(tx -> applyAiTurn(stored, qualification, latencyMs));
        if (!turn.replied()) {
            return new InboxResult(stored.conversationId(), false, null);
        }

        outboundMessenger.sendText(phone, qualification.reply());
        if (turn.handoff() != null) {
            handoffService.requestHandoff(turn.handoff());
        }
        return new InboxResult(stored.conversationId(), false, qualification.reply());
    }

    private StoredMessage store(InboundMessage inbound, String phone, String body) {
        String providerId = blankToNull(inbound.providerMessageId());
        if (providerId != null) {
            int claimed = receipts.claim(
                    UUID.randomUUID(), inbound.channel(), providerId, Hashes.sha256Hex(body), Time.now());
            if (claimed == 0) {
                UUID conversationId = messages.findByProviderMessageId(providerId)
                        .map(MessageEntity::getConversationId)
                        .orElse(null);
                return StoredMessage.duplicateOf(conversationId);
            }
        }

        ConversationEntity conversation = lockOpenConversation(phone, inbound.channel());
        if (inbound.customerName() != null && !inbound.customerName().isBlank()) {
            conversation.setCustomerName(inbound.customerName().trim());
        }

        // Taken after the lock, so created_at follows the order in which messages were accepted.
        Instant now = Time.now();
        MessageEntity message = messages.save(new MessageEntity(
                UUID.randomUUID(),
                conversation.getId(),
                "IN",
                "CUSTOMER",
                null,
                body,
                providerId,
                now
        ));
        conversation.setUnreadCount(conversation.getUnreadCount() + 1);
        conversation.recordMessage(body, now);
        leadService.ensureLead(conversation.getId(), phone, conversation.getCustomerName());

        if (!conversation.isHandledByAi()) {
            return new StoredMessage(conversation.getId(), message.getId(), now, false, null);
        }
        List<String> history = messages.findByConversationIdOrderByCreatedAtAsc(conversation.getId()).stream()
                .map(m -> m.getSenderType() + ": " + m.getBody())
                .toList();
        return new StoredMessage(conversation.getId(), message.getId(), now, false, new QualificationRequest(
                conversation.getCustomerName(),
                body,
                history,
                inbound.forceAiFailure(),
                DemoLocale.firstPresent(inbound.locale(), demoLocale)
        ));
    }

    private ConversationEntity lockOpenConversation(String phone, String channel) {
        return conversations.findOpenByPhoneForUpdate(phone).orElseGet(() -> {
            conversations.insertUnlessOpen(UUID.randomUUID(), phone, channel, Time.now());
            // Empty only if a concurrent request resolved it in between; the provider retries.
            return conversations.findOpenByPhoneForUpdate(phone)
                    .orElseThrow(() -> new IllegalStateException("Conversation was resolved while receiving a message"));
        });
    }

    private AiTurn applyAiTurn(StoredMessage inbound, QualificationResult qualification, int latencyMs) {
        ConversationEntity conversation = conversations.findByIdForUpdate(inbound.conversationId()).orElseThrow();
        boolean aiFailed = "FALLBACK".equals(qualification.source());
        attempts.save(new QualificationAttemptEntity(
                UUID.randomUUID(),
                inbound.conversationId(),
                qualification.source(),
                !aiFailed,
                latencyMs,
                aiFailed ? "fallback" : null,
                Time.now()
        ));

        // A person may have taken over, or the customer may have written again, while the AI was
        // thinking. The answer is stale in both cases; a newer message gets its own full answer.
        if (!conversation.isHandledByAi() || messages.existsNewerInbound(
                conversation.getId(), inbound.messageId(), inbound.receivedAt())) {
            return AiTurn.DISCARDED;
        }

        AgentSettings settings = settingsService.current();
        boolean qualified = qualification.complete()
                && qualification.score() >= settings.qualificationThreshold();
        LeadView lead = leadService.applyQualification(
                conversation.getId(),
                conversation.getCustomerName(),
                qualification.intent(),
                qualification.budget(),
                qualification.timeline(),
                qualification.score(),
                qualification.summary(),
                qualified,
                qualification.source()
        );

        recordReply(conversation, inbound, qualification.reply());
        conversation.setAiTurnCount(conversation.getAiTurnCount() + 1);

        String handoffReason = handoffReason(conversation, settings, qualification.personRequested(), qualified, aiFailed);
        if (handoffReason == null) {
            return new AiTurn(true, null);
        }
        leadService.markHandoff(conversation.getId());
        conversation.waitForPerson(inbound.receivedAt());
        return new AiTurn(true, new HandoffCommand(
                conversation.getId(),
                conversation.getCustomerName(),
                conversation.getCustomerPhone(),
                handoffReason,
                lead.summary()
        ));
    }

    private static String handoffReason(
            ConversationEntity conversation, AgentSettings settings, boolean personRequested, boolean qualified, boolean aiFailed) {
        if (personRequested) {
            return "REQUESTED";
        }
        if (qualified) {
            return "QUALIFIED";
        }
        if (aiFailed && settings.handoffOnAiFailure()) {
            return "AI_FAILURE";
        }
        return conversation.getAiTurnCount() >= settings.maxAiTurns() ? "STUCK" : null;
    }

    private void recordReply(ConversationEntity conversation, StoredMessage inbound, String reply) {
        Instant now = Time.now();
        MessageEntity outbound = messages.save(new MessageEntity(
                UUID.randomUUID(),
                conversation.getId(),
                "OUT",
                "AI",
                null,
                reply,
                null,
                now
        ));
        conversation.recordMessage(reply, now);
        timings.save(new ResponseTimingEntity(
                UUID.randomUUID(),
                conversation.getId(),
                inbound.messageId(),
                outbound.getId(),
                (int) Math.max(0, Duration.between(inbound.receivedAt(), now).toMillis()),
                now
        ));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private static String requireBody(String value) {
        String body = value == null ? "" : value.trim();
        if (body.isBlank()) {
            throw ApiException.badRequest("A mensagem não pode estar vazia.");
        }
        if (body.length() > MAX_BODY_LENGTH) {
            throw ApiException.badRequest("A mensagem é longa demais.");
        }
        return body;
    }

    static String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            throw ApiException.badRequest("Telefone obrigatório.");
        }
        String digits = phone.replaceAll("[^0-9+]", "");
        if (digits.length() < 8 || digits.length() > 20) {
            throw ApiException.badRequest("Telefone inválido.");
        }
        return digits;
    }

    /** The committed inbound message. {@code aiRequest} is null when the AI must stay silent. */
    private record StoredMessage(
            UUID conversationId,
            UUID messageId,
            Instant receivedAt,
            boolean duplicate,
            QualificationRequest aiRequest
    ) {
        static StoredMessage duplicateOf(UUID conversationId) {
            return new StoredMessage(conversationId, null, null, true, null);
        }
    }

    private record AiTurn(boolean replied, HandoffCommand handoff) {
        static final AiTurn DISCARDED = new AiTurn(false, null);
    }
}
