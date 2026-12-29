package com.gustavogebhardt.atende.handoff;

import java.util.UUID;

public interface HandoffService {

    HandoffResult requestHandoff(HandoffCommand command);

    long count();

    long countByConversation(UUID conversationId);
}
