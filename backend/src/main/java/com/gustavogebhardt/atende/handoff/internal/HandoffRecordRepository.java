package com.gustavogebhardt.atende.handoff.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface HandoffRecordRepository extends JpaRepository<HandoffRecordEntity, UUID> {

    long countByConversationId(UUID conversationId);
}
