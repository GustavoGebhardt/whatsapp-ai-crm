package com.gustavogebhardt.atende.conversation.internal;

import com.gustavogebhardt.atende.conversation.ConversationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "conversations")
public class ConversationEntity {

    private static final int PREVIEW_LENGTH = 280;

    @Id
    private UUID id;

    @Column(name = "customer_phone", nullable = false)
    private String customerPhone;

    @Column(name = "customer_name")
    private String customerName;

    @Column(nullable = false)
    private String channel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ConversationStatus status;

    @Column(name = "ai_paused", nullable = false)
    private boolean aiPaused;

    @Column(name = "assigned_agent_id")
    private UUID assignedAgentId;

    @Column(name = "waiting_since")
    private Instant waitingSince;

    @Column(name = "last_message_at")
    private Instant lastMessageAt;

    @Column(name = "last_message_preview")
    private String lastMessagePreview;

    @Column(name = "unread_count", nullable = false)
    private int unreadCount;

    @Column(name = "ai_turn_count", nullable = false)
    private int aiTurnCount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ConversationEntity() {
    }

    public ConversationEntity(UUID id, String customerPhone, String customerName, String channel, Instant now) {
        this.id = id;
        this.customerPhone = customerPhone;
        this.customerName = customerName;
        this.channel = channel;
        this.status = ConversationStatus.OPEN;
        this.aiPaused = false;
        this.unreadCount = 0;
        this.aiTurnCount = 0;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getChannel() {
        return channel;
    }

    public ConversationStatus getStatus() {
        return status;
    }

    /** Leaves the queue. To enter it, see {@link #waitForPerson}. */
    public void setStatus(ConversationStatus status) {
        this.status = status;
        this.waitingSince = null;
    }

    /** Puts the conversation in the queue for people and silences the AI. */
    public void waitForPerson(Instant since) {
        this.status = ConversationStatus.WAITING_HUMAN;
        this.waitingSince = since;
        this.aiPaused = true;
    }

    public Instant getWaitingSince() {
        return waitingSince;
    }

    public boolean isAiPaused() {
        return aiPaused;
    }

    public void setAiPaused(boolean aiPaused) {
        this.aiPaused = aiPaused;
    }

    public UUID getAssignedAgentId() {
        return assignedAgentId;
    }

    public void setAssignedAgentId(UUID assignedAgentId) {
        this.assignedAgentId = assignedAgentId;
    }

    public Instant getLastMessageAt() {
        return lastMessageAt;
    }

    public String getLastMessagePreview() {
        return lastMessagePreview;
    }

    /** Updates the inbox preview, which is shorter than a message body can be. */
    public void recordMessage(String body, Instant at) {
        this.lastMessageAt = at;
        this.lastMessagePreview = preview(body);
        this.updatedAt = at;
    }

    private static String preview(String body) {
        if (body.length() <= PREVIEW_LENGTH) {
            return body;
        }
        int end = PREVIEW_LENGTH - 3;
        if (Character.isHighSurrogate(body.charAt(end - 1))) {
            end--;
        }
        return body.substring(0, end) + "...";
    }

    /** The AI may answer only while the conversation is open and nobody has paused it. */
    public boolean isHandledByAi() {
        return status == ConversationStatus.OPEN && !aiPaused;
    }

    public int getUnreadCount() {
        return unreadCount;
    }

    public void setUnreadCount(int unreadCount) {
        this.unreadCount = unreadCount;
    }

    public int getAiTurnCount() {
        return aiTurnCount;
    }

    public void setAiTurnCount(int aiTurnCount) {
        this.aiTurnCount = aiTurnCount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
