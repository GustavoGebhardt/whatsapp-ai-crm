package com.gustavogebhardt.atende.settings.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "agent_settings")
public class AgentSettingsEntity {

    @Id
    private short id = 1;

    @Column(name = "business_name", nullable = false)
    private String businessName;

    @Column(nullable = false)
    private String greeting;

    @Column(name = "qualification_threshold", nullable = false)
    private int qualificationThreshold;

    @Column(name = "max_ai_turns", nullable = false)
    private int maxAiTurns;

    @Column(name = "ai_timeout_ms", nullable = false)
    private int aiTimeoutMs;

    @Column(name = "ai_max_retries", nullable = false)
    private int aiMaxRetries;

    @Column(name = "handoff_on_ai_failure", nullable = false)
    private boolean handoffOnAiFailure;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected AgentSettingsEntity() {
    }

    public short getId() {
        return id;
    }

    public String getBusinessName() {
        return businessName;
    }

    public void setBusinessName(String businessName) {
        this.businessName = businessName;
    }

    public String getGreeting() {
        return greeting;
    }

    public void setGreeting(String greeting) {
        this.greeting = greeting;
    }

    public int getQualificationThreshold() {
        return qualificationThreshold;
    }

    public void setQualificationThreshold(int qualificationThreshold) {
        this.qualificationThreshold = qualificationThreshold;
    }

    public int getMaxAiTurns() {
        return maxAiTurns;
    }

    public void setMaxAiTurns(int maxAiTurns) {
        this.maxAiTurns = maxAiTurns;
    }

    public int getAiTimeoutMs() {
        return aiTimeoutMs;
    }

    public void setAiTimeoutMs(int aiTimeoutMs) {
        this.aiTimeoutMs = aiTimeoutMs;
    }

    public int getAiMaxRetries() {
        return aiMaxRetries;
    }

    public void setAiMaxRetries(int aiMaxRetries) {
        this.aiMaxRetries = aiMaxRetries;
    }

    public boolean isHandoffOnAiFailure() {
        return handoffOnAiFailure;
    }

    public void setHandoffOnAiFailure(boolean handoffOnAiFailure) {
        this.handoffOnAiFailure = handoffOnAiFailure;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
