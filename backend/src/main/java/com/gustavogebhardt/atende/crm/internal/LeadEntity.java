package com.gustavogebhardt.atende.crm.internal;

import com.gustavogebhardt.atende.crm.LeadStage;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "leads")
public class LeadEntity {

    @Id
    private UUID id;

    @Column(name = "conversation_id", nullable = false, unique = true)
    private UUID conversationId;

    private String name;

    @Column(nullable = false)
    private String phone;

    private String intent;
    private String budget;
    private String timeline;
    private Integer score;
    private String summary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LeadStage stage;

    @Column(nullable = false)
    private boolean qualified;

    @Column(name = "qualification_source")
    private String qualificationSource;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected LeadEntity() {
    }

    public LeadEntity(UUID id, UUID conversationId, String name, String phone, LeadStage stage, Instant now) {
        this.id = id;
        this.conversationId = conversationId;
        this.name = name;
        this.phone = phone;
        this.stage = stage;
        this.qualified = false;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getConversationId() {
        return conversationId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public String getIntent() {
        return intent;
    }

    public void setIntent(String intent) {
        this.intent = intent;
    }

    public String getBudget() {
        return budget;
    }

    public void setBudget(String budget) {
        this.budget = budget;
    }

    public String getTimeline() {
        return timeline;
    }

    public void setTimeline(String timeline) {
        this.timeline = timeline;
    }

    public Integer getScore() {
        return score;
    }

    public void setScore(Integer score) {
        this.score = score;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public LeadStage getStage() {
        return stage;
    }

    public void setStage(LeadStage stage) {
        this.stage = stage;
    }

    public boolean isQualified() {
        return qualified;
    }

    public void setQualified(boolean qualified) {
        this.qualified = qualified;
    }

    public String getQualificationSource() {
        return qualificationSource;
    }

    public void setQualificationSource(String qualificationSource) {
        this.qualificationSource = qualificationSource;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
