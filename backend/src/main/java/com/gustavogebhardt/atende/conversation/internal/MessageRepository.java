package com.gustavogebhardt.atende.conversation.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<MessageEntity, UUID> {

    List<MessageEntity> findByConversationIdOrderByCreatedAtAsc(UUID conversationId);

    Optional<MessageEntity> findByProviderMessageId(String providerMessageId);

    long countByDirection(String direction);
}
