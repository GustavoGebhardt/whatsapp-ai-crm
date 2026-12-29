package com.gustavogebhardt.atende.conversation.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "webhook_receipts")
public class WebhookReceiptEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String provider;

    @Column(name = "external_id", nullable = false)
    private String externalId;

    @Column(name = "payload_hash", nullable = false)
    private String payloadHash;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    protected WebhookReceiptEntity() {
    }

    public WebhookReceiptEntity(UUID id, String provider, String externalId, String payloadHash, Instant receivedAt) {
        this.id = id;
        this.provider = provider;
        this.externalId = externalId;
        this.payloadHash = payloadHash;
        this.receivedAt = receivedAt;
    }
}
