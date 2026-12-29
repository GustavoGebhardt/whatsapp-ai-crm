package com.gustavogebhardt.atende.settings;

import java.time.Instant;

public record AgentSettings(
        String businessName,
        String greeting,
        int qualificationThreshold,
        int maxAiTurns,
        int aiTimeoutMs,
        int aiMaxRetries,
        boolean handoffOnAiFailure,
        Instant updatedAt
) {
}
