package com.gustavogebhardt.atende.conversation.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "messages")
public class MessageEntity {

    @Id
    private UUID id;

    @Column(name = "conversation_id", nullable = false)
    private UUID conversationId;

    @Column(nullable = false)
    private String direction;

    @Column(name = "sender_type", nullable = false)
    private String senderType;

    @Column(name = "sender_user_id")
    private UUID senderUserId;

    @Column(nullable = false)
    private String body;

    @Column(name = "provider_message_id")
    private String providerMessageId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected MessageEntity() {
    }

    public MessageEntity(
            UUID id,
            UUID conversationId,
            String direction,
            String senderType,
            UUID senderUserId,
            String body,
            String providerMessageId,
            Instant createdAt
    ) {
        this.id = id;
        this.conversationId = conversationId;
        this.direction = direction;
        this.senderType = senderType;
        this.senderUserId = senderUserId;
        this.body = body;
        this.providerMessageId = providerMessageId;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getConversationId() {
        return conversationId;
    }

    public String getDirection() {
        return direction;
    }

    public String getSenderType() {
        return senderType;
    }

    public UUID getSenderUserId() {
        return senderUserId;
    }

    public String getBody() {
        return body;
    }

    public String getProviderMessageId() {
        return providerMessageId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
