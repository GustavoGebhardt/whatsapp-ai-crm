package com.gustavogebhardt.atende.crm.internal;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeadRepository extends JpaRepository<LeadEntity, UUID> {

    Optional<LeadEntity> findByConversationId(UUID conversationId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LeadEntity l where l.id = :id")
    Optional<LeadEntity> findByIdForUpdate(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from LeadEntity l where l.conversationId = :conversationId")
    Optional<LeadEntity> findByConversationIdForUpdate(UUID conversationId);

    List<LeadEntity> findAllByOrderByUpdatedAtDesc();
}
