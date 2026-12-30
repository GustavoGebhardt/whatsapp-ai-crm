package com.gustavogebhardt.atende.crm;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeadService {

    LeadView ensureLead(UUID conversationId, String phone, String name);

    LeadView applyQualification(
            UUID conversationId,
            String name,
            String intent,
            String budget,
            String timeline,
            Integer score,
            String summary,
            boolean qualified,
            String source
    );

    LeadView updateStage(UUID leadId, LeadStage stage);

    LeadView markHandoff(UUID conversationId);

    /** Moves the lead back out of the handoff stage when a person returns the conversation to the AI. */
    void markReturnedToAi(UUID conversationId);

    Optional<LeadView> findByConversation(UUID conversationId);

    List<LeadView> listAll();
}
