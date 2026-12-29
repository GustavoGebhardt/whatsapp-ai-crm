package com.gustavogebhardt.atende.conversation;

public interface InboxService {

    InboxResult receive(InboundMessage message);
}
