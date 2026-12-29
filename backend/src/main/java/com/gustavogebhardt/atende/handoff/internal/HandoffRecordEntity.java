package com.gustavogebhardt.atende.handoff.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "handoff_records")
public class HandoffRecordEntity {

    @Id
    private UUID id;

    @Column(name = "conversation_id", nullable = false)
    private UUID conversationId;

    @Column(nullable = false)
    private String reason;

    @Column(nullable = false)
    private String adapter;

    @Column(name = "external_ref")
    private String externalRef;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected HandoffRecordEntity() {
    }

    public HandoffRecordEntity(UUID id, UUID conversationId, String reason, String adapter, String externalRef, Instant createdAt) {
        this.id = id;
        this.conversationId = conversationId;
        this.reason = reason;
        this.adapter = adapter;
        this.externalRef = externalRef;
        this.createdAt = createdAt;
    }
}
