package com.gustavogebhardt.atende.conversation.internal;

import com.gustavogebhardt.atende.conversation.ConversationQueryService;
import com.gustavogebhardt.atende.conversation.ConversationStatus;
import com.gustavogebhardt.atende.crm.LeadService;
import com.gustavogebhardt.atende.identity.UserDirectory;
import com.gustavogebhardt.atende.shared.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class JpaConversationQueryService implements ConversationQueryService {

    private final ConversationRepository conversations;
    private final MessageRepository messages;
    private final UserDirectory users;
    private final LeadService leads;

    public JpaConversationQueryService(
            ConversationRepository conversations,
            MessageRepository messages,
            UserDirectory users,
            LeadService leads
    ) {
        this.conversations = conversations;
        this.messages = messages;
        this.users = users;
        this.leads = leads;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConversationSummary> list(String status) {
        List<ConversationEntity> entities;
        if (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)) {
            entities = conversations.findAllByOrderByLastMessageAtDesc();
        } else {
            entities = conversations.findByStatusOrderByLastMessageAtDesc(parseStatus(status));
        }
        Map<UUID, String> lastInbound = messages.findLastInbound(
                        entities.stream().map(ConversationEntity::getId).toList()).stream()
                .collect(Collectors.toMap(MessageRepository.LastInbound::getConversationId, MessageRepository.LastInbound::getBody));
        return entities.stream().map(entity -> toSummary(entity, lastInbound.get(entity.getId()))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ConversationDetail get(UUID id) {
        ConversationEntity conversation = conversations.findById(id)
                .orElseThrow(() -> ApiException.notFound("Conversa não encontrada."));
        List<MessageView> messageViews = messages.findByConversationIdOrderByCreatedAtAsc(id).stream()
                .map(this::toMessage)
                .toList();
        String lastInbound = messageViews.stream()
                .filter(message -> "IN".equals(message.direction()))
                .reduce((earlier, later) -> later)
                .map(MessageView::body)
                .orElse(null);
        return new ConversationDetail(
                toSummary(conversation, lastInbound),
                messageViews,
                leads.findByConversation(id).orElse(null)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ConversationDetail> findOpenByPhone(String phone) {
        return conversations
                .findFirstByCustomerPhoneAndStatusNotOrderByCreatedAtDesc(phone, ConversationStatus.RESOLVED)
                .map(conversation -> get(conversation.getId()));
    }

    private static ConversationStatus parseStatus(String status) {
        try {
            return ConversationStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw ApiException.badRequest("Status de conversa inválido.");
        }
    }

    private ConversationSummary toSummary(ConversationEntity entity, String lastInbound) {
        String agentName = entity.getAssignedAgentId() == null
                ? null
                : users.findById(entity.getAssignedAgentId()).map(u -> u.displayName()).orElse(null);
        return new ConversationSummary(
                entity.getId(),
                entity.getCustomerPhone(),
                entity.getCustomerName(),
                entity.getChannel(),
                entity.getStatus(),
                entity.isAiPaused(),
                entity.getAssignedAgentId(),
                agentName,
                entity.getLastMessagePreview(),
                entity.getLastMessageAt(),
                lastInbound,
                entity.getWaitingSince(),
                entity.getUnreadCount()
        );
    }

    private MessageView toMessage(MessageEntity entity) {
        String senderName = switch (entity.getSenderType()) {
            case "CUSTOMER" -> "Cliente";
            case "AI" -> "Agente IA";
            case "AGENT" -> entity.getSenderUserId() == null
                    ? "Atendente"
                    : users.findById(entity.getSenderUserId()).map(u -> u.displayName()).orElse("Atendente");
            default -> "Sistema";
        };
        return new MessageView(
                entity.getId(),
                entity.getDirection(),
                entity.getSenderType(),
                senderName,
                entity.getBody(),
                entity.getCreatedAt()
        );
    }
}
