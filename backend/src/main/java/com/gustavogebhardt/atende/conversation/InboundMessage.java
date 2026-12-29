package com.gustavogebhardt.atende.conversation;

public record InboundMessage(
        String channel,
        String customerPhone,
        String customerName,
        String body,
        String providerMessageId,
        boolean forceAiFailure
) {
}
