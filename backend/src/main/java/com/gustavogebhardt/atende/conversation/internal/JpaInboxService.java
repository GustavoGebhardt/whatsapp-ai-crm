package com.gustavogebhardt.atende.conversation.internal;

import com.gustavogebhardt.atende.agent.QualificationAgent;
import com.gustavogebhardt.atende.agent.QualificationRequest;
import com.gustavogebhardt.atende.agent.QualificationResult;
import com.gustavogebhardt.atende.conversation.ConversationStatus;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class JpaInboxService implements InboxService {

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
        this.demoLocale = DemoLocale.normalize(demoLocale);
    }

    @Override
    @Transactional
    public InboxResult receive(InboundMessage inbound) {
        String phone = normalizePhone(inbound.customerPhone());
        String body = inbound.body() == null ? "" : inbound.body().trim();
        if (body.isBlank()) {
            throw ApiException.badRequest("A mensagem não pode estar vazia.");
        }
        if (body.length() > 4000) {
            throw ApiException.badRequest("A mensagem é longa demais.");
        }

        String providerId = inbound.providerMessageId();
        if (providerId != null && !providerId.isBlank()) {
            var existing = receipts.findByProviderAndExternalId(inbound.channel(), providerId);
            if (existing.isPresent()) {
                ConversationEntity conversation = conversations
                        .findFirstByCustomerPhoneAndStatusNotOrderByCreatedAtDesc(phone, ConversationStatus.RESOLVED)
                        .orElse(null);
                return new InboxResult(conversation == null ? null : conversation.getId(), true, null);
            }
            try {
                receipts.saveAndFlush(new WebhookReceiptEntity(
                        UUID.randomUUID(),
                        inbound.channel(),
                        providerId,
                        Hashes.sha256Hex(body),
                        Time.now()
                ));
            } catch (DataIntegrityViolationException ex) {
                return new InboxResult(null, true, null);
            }
        }

        Instant now = Time.now();
        ConversationEntity conversation = conversations
                .findFirstByCustomerPhoneAndStatusNotOrderByCreatedAtDesc(phone, ConversationStatus.RESOLVED)
                .orElseGet(() -> conversations.save(new ConversationEntity(
                        UUID.randomUUID(),
                        phone,
                        inbound.customerName(),
                        inbound.channel(),
                        now
                )));
        if (inbound.customerName() != null && !inbound.customerName().isBlank()) {
            conversation.setCustomerName(inbound.customerName().trim());
        }

        MessageEntity inboundMessage = messages.save(new MessageEntity(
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
        touch(conversation, body, now);
        leadService.ensureLead(conversation.getId(), phone, conversation.getCustomerName());

        if (conversation.isAiPaused() || conversation.getStatus() == ConversationStatus.ASSIGNED) {
            conversations.save(conversation);
            return new InboxResult(conversation.getId(), false, null);
        }

        AgentSettings settings = settingsService.current();
        List<String> history = messages.findByConversationIdOrderByCreatedAtAsc(conversation.getId()).stream()
                .map(m -> m.getSenderType() + ": " + m.getBody())
                .toList();

        long started = System.nanoTime();
        QualificationResult qualification = qualificationAgent.qualify(new QualificationRequest(
                conversation.getCustomerName(),
                body,
                history,
                inbound.forceAiFailure(),
                DemoLocale.firstPresent(inbound.locale(), demoLocale)
        ));
        int latencyMs = (int) Duration.ofNanos(System.nanoTime() - started).toMillis();
        boolean aiFailed = "FALLBACK".equals(qualification.source());
        attempts.save(new QualificationAttemptEntity(
                UUID.randomUUID(),
                conversation.getId(),
                qualification.source(),
                !aiFailed,
                latencyMs,
                aiFailed ? "fallback" : null,
                Time.now()
        ));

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

        conversation.setAiTurnCount(conversation.getAiTurnCount() + 1);
        boolean stuck = conversation.getAiTurnCount() >= settings.maxAiTurns() && !qualified;
        boolean handoff = qualified
                || stuck
                || (aiFailed && settings.handoffOnAiFailure());

        String reply = qualification.reply();
        MessageEntity outbound = persistOutbound(conversation, reply, "AI", null);
        recordTiming(conversation.getId(), inboundMessage, outbound);

        if (handoff) {
            String reason = qualified ? "QUALIFIED" : (aiFailed ? "AI_FAILURE" : "STUCK");
            handoffService.requestHandoff(new HandoffCommand(
                    conversation.getId(),
                    conversation.getCustomerName(),
                    conversation.getCustomerPhone(),
                    reason,
                    lead.summary()
            ));
            leadService.markHandoff(conversation.getId());
            conversation.setStatus(ConversationStatus.WAITING_HUMAN);
            conversation.setAiPaused(true);
        }

        conversations.save(conversation);
        outboundMessenger.sendText(conversation.getCustomerPhone(), reply);
        return new InboxResult(conversation.getId(), false, reply);
    }

    private MessageEntity persistOutbound(ConversationEntity conversation, String body, String senderType, UUID userId) {
        Instant now = Time.now();
        MessageEntity outbound = messages.save(new MessageEntity(
                UUID.randomUUID(),
                conversation.getId(),
                "OUT",
                senderType,
                userId,
                body,
                null,
                now
        ));
        touch(conversation, body, now);
        return outbound;
    }

    private void recordTiming(UUID conversationId, MessageEntity inbound, MessageEntity outbound) {
        int responseMs = (int) Math.max(0, Duration.between(inbound.getCreatedAt(), outbound.getCreatedAt()).toMillis());
        timings.save(new ResponseTimingEntity(
                UUID.randomUUID(),
                conversationId,
                inbound.getId(),
                outbound.getId(),
                responseMs,
                Time.now()
        ));
    }

    private void touch(ConversationEntity conversation, String preview, Instant now) {
        conversation.setLastMessageAt(now);
        conversation.setLastMessagePreview(preview.length() > 280 ? preview.substring(0, 277) + "..." : preview);
        conversation.setUpdatedAt(now);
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
}
