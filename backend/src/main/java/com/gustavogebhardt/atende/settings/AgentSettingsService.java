package com.gustavogebhardt.atende.settings;

public interface AgentSettingsService {

    AgentSettings current();

    AgentSettings update(AgentSettingsUpdate update);

    record AgentSettingsUpdate(
            String businessName,
            String greeting,
            int qualificationThreshold,
            int maxAiTurns,
            int aiTimeoutMs,
            int aiMaxRetries,
            boolean handoffOnAiFailure
    ) {
    }
}
