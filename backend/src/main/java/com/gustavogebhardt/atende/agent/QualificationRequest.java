package com.gustavogebhardt.atende.agent;

import java.util.List;

public record QualificationRequest(
        String customerName,
        String latestMessage,
        List<String> history,
        boolean forceFailure
) {
}
