package com.gustavogebhardt.atende.handoff;

public interface CrmHandoffPort {

    HandoffResult handoff(HandoffCommand command);
}
