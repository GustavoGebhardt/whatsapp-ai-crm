package com.gustavogebhardt.atende.conversation.internal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<MessageEntity, UUID> {

    List<MessageEntity> findByConversationIdOrderByCreatedAtAsc(UUID conversationId);

    Optional<MessageEntity> findByProviderMessageId(String providerMessageId);

    /** What each customer said last. The list shows their words, not the automatic reply that followed. */
    @Query(nativeQuery = true, value = """
            select distinct on (conversation_id) conversation_id as conversationId, body
            from messages
            where direction = 'IN' and conversation_id in (:conversationIds)
            order by conversation_id, created_at desc
            """)
    List<LastInbound> findLastInbound(Collection<UUID> conversationIds);

    @Query("""
            select count(m) > 0 from MessageEntity m
            where m.conversationId = :conversationId
              and m.direction = 'IN'
              and m.id <> :messageId
              and m.createdAt > :createdAt
            """)
    boolean existsNewerInbound(UUID conversationId, UUID messageId, Instant createdAt);

    interface LastInbound {

        UUID getConversationId();

        String getBody();
    }
}
