package com.gustavogebhardt.atende.conversation;

import java.util.UUID;

public record InboxResult(
        UUID conversationId,
        boolean duplicate,
        String reply
) {
}
