package com.gustavogebhardt.atende.conversation;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ConversationQueryService {

    List<ConversationSummary> list(String status);

    ConversationDetail get(UUID id);

    java.util.Optional<ConversationDetail> findOpenByPhone(String phone);

    record ConversationSummary(
            UUID id,
            String customerPhone,
            String customerName,
            String channel,
            ConversationStatus status,
            boolean aiPaused,
            UUID assignedAgentId,
            String assignedAgentName,
            String lastMessagePreview,
            Instant lastMessageAt,
            int unreadCount
    ) {
    }

    record MessageView(
            UUID id,
            String direction,
            String senderType,
            String senderName,
            String body,
            Instant createdAt
    ) {
    }

    record ConversationDetail(
            ConversationSummary conversation,
            List<MessageView> messages,
            com.gustavogebhardt.atende.crm.LeadView lead
    ) {
    }
}
