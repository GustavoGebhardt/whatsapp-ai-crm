package com.gustavogebhardt.atende.crm.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeadRepository extends JpaRepository<LeadEntity, UUID> {

    Optional<LeadEntity> findByConversationId(UUID conversationId);

    List<LeadEntity> findAllByOrderByUpdatedAtDesc();
}
