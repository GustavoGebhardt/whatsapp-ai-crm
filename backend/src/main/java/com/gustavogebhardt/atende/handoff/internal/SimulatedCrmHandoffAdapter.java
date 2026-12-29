package com.gustavogebhardt.atende.handoff.internal;

import com.gustavogebhardt.atende.handoff.CrmHandoffPort;
import com.gustavogebhardt.atende.handoff.HandoffCommand;
import com.gustavogebhardt.atende.handoff.HandoffResult;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@ConditionalOnProperty(name = "atende.chatwoot.enabled", havingValue = "false", matchIfMissing = true)
public class SimulatedCrmHandoffAdapter implements CrmHandoffPort {

    @Override
    public HandoffResult handoff(HandoffCommand command) {
        return new HandoffResult("simulated", "sim-cw-" + UUID.randomUUID());
    }
}
