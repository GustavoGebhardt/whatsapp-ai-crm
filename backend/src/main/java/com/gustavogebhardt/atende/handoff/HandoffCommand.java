package com.gustavogebhardt.atende.handoff;

import java.util.UUID;

public record HandoffCommand(
        UUID conversationId,
        String customerName,
        String customerPhone,
        String reason,
        String summary
) {
}
