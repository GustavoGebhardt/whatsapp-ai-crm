package com.gustavogebhardt.atende.conversation.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "qualification_attempts")
public class QualificationAttemptEntity {

    @Id
    private UUID id;

    @Column(name = "conversation_id", nullable = false)
    private UUID conversationId;

    @Column(nullable = false)
    private String provider;

    @Column(nullable = false)
    private boolean success;

    @Column(name = "latency_ms")
    private Integer latencyMs;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected QualificationAttemptEntity() {
    }

    public QualificationAttemptEntity(
            UUID id,
            UUID conversationId,
            String provider,
            boolean success,
            Integer latencyMs,
            String errorMessage,
            Instant createdAt
    ) {
        this.id = id;
        this.conversationId = conversationId;
        this.provider = provider;
        this.success = success;
        this.latencyMs = latencyMs;
        this.errorMessage = errorMessage;
        this.createdAt = createdAt;
    }
}
