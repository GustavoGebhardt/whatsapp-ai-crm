package com.gustavogebhardt.atende.conversation.internal;

import com.gustavogebhardt.atende.conversation.ConversationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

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

    long countByStatus(ConversationStatus status);
}
