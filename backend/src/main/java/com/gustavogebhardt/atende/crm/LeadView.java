package com.gustavogebhardt.atende.crm;

import java.time.Instant;
import java.util.UUID;

public record LeadView(
        UUID id,
        UUID conversationId,
        String name,
        String phone,
        String intent,
        String budget,
        String timeline,
        Integer score,
        String summary,
        LeadStage stage,
        boolean qualified,
        String qualificationSource,
        Instant updatedAt
) {
}
