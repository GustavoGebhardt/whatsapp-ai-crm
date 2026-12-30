package com.gustavogebhardt.atende.conversation.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ResponseTimingRepository extends JpaRepository<ResponseTimingEntity, UUID> {
}
