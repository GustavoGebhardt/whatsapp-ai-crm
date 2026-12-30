package com.gustavogebhardt.atende.handoff;

import java.util.UUID;

public interface HandoffService {

    /** Calls the external CRM. Do not call it inside a transaction. */
    HandoffResult requestHandoff(HandoffCommand command);

    long countByConversation(UUID conversationId);
}
