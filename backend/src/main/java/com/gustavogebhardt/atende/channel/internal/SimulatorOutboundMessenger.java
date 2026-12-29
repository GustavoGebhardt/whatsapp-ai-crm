package com.gustavogebhardt.atende.channel.internal;

import com.gustavogebhardt.atende.shared.OutboundMessenger;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "atende.whatsapp.enabled", havingValue = "false", matchIfMissing = true)
public class SimulatorOutboundMessenger implements OutboundMessenger {

    @Override
    public void sendText(String customerPhone, String body) {
        // Messages are already persisted; the simulator UI polls the thread.
    }
}
