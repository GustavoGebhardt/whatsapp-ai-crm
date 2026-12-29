package com.gustavogebhardt.atende.conversation.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface QualificationAttemptRepository extends JpaRepository<QualificationAttemptEntity, UUID> {
}
