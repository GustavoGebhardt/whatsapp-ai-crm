package com.gustavogebhardt.atende.shared;

/**
 * Port used by the conversation module to deliver a text reply to the customer.
 * Implemented by the active channel adapter (simulator or WhatsApp Cloud API).
 */
public interface OutboundMessenger {

    void sendText(String customerPhone, String body);
}
