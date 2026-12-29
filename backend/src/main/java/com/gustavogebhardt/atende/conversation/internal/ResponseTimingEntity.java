package com.gustavogebhardt.atende.conversation.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "response_timings")
public class ResponseTimingEntity {

    @Id
    private UUID id;

    @Column(name = "conversation_id", nullable = false)
    private UUID conversationId;

    @Column(name = "inbound_message_id", nullable = false)
    private UUID inboundMessageId;

    @Column(name = "outbound_message_id", nullable = false)
    private UUID outboundMessageId;

    @Column(name = "response_ms", nullable = false)
    private int responseMs;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ResponseTimingEntity() {
    }

    public ResponseTimingEntity(
            UUID id,
            UUID conversationId,
            UUID inboundMessageId,
            UUID outboundMessageId,
            int responseMs,
            Instant createdAt
    ) {
        this.id = id;
        this.conversationId = conversationId;
        this.inboundMessageId = inboundMessageId;
        this.outboundMessageId = outboundMessageId;
        this.responseMs = responseMs;
        this.createdAt = createdAt;
    }

    public int getResponseMs() {
        return responseMs;
    }
}
