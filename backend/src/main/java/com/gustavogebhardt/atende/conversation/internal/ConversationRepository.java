package com.gustavogebhardt.atende.conversation.internal;

import com.gustavogebhardt.atende.conversation.ConversationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConversationRepository extends JpaRepository<ConversationEntity, UUID> {

    Optional<ConversationEntity> findFirstByCustomerPhoneAndStatusNotOrderByCreatedAtDesc(
            String customerPhone,
            ConversationStatus status
    );

    List<ConversationEntity> findAllByOrderByLastMessageAtDesc();

    List<ConversationEntity> findByStatusOrderByLastMessageAtDesc(ConversationStatus status);

    /**
     * Every state change goes through this row lock, so a human takeover and an AI reply
     * can never overwrite each other.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ConversationEntity c where c.id = :id")
    Optional<ConversationEntity> findByIdForUpdate(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select c from ConversationEntity c
            where c.customerPhone = :phone
              and c.status <> com.gustavogebhardt.atende.conversation.ConversationStatus.RESOLVED
            """)
    Optional<ConversationEntity> findOpenByPhoneForUpdate(String phone);

    /**
     * Two first messages from the same customer can arrive together. The partial unique index
     * lets one insert win; the other becomes a no-op instead of a failed transaction.
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into conversations (id, customer_phone, channel, status, created_at, updated_at)
            values (:id, :phone, :channel, 'OPEN', :now, :now)
            on conflict (customer_phone) where status <> 'RESOLVED' do nothing
            """)
    int insertUnlessOpen(UUID id, String phone, String channel, Instant now);

    /** Touches only the counter: reading a conversation must not write back a stale status. */
    @Modifying
    @Query("update ConversationEntity c set c.unreadCount = 0 where c.id = :id and c.unreadCount > 0")
    int markRead(UUID id);
}
