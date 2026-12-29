package com.gustavogebhardt.atende.conversation;

public record InboundMessage(
        String channel,
        String customerPhone,
        String customerName,
        String body,
        String providerMessageId,
        boolean forceAiFailure,
        String locale
) {
    public InboundMessage(
            String channel,
            String customerPhone,
            String customerName,
            String body,
            String providerMessageId,
            boolean forceAiFailure
    ) {
        this(channel, customerPhone, customerName, body, providerMessageId, forceAiFailure, null);
    }
}
