package com.gustavogebhardt.atende.agent;

import com.gustavogebhardt.atende.shared.DemoLocale;

import java.util.List;

public record QualificationRequest(
        String customerName,
        String latestMessage,
        List<String> history,
        boolean forceFailure,
        String locale
) {
    public QualificationRequest(String customerName, String latestMessage, List<String> history, boolean forceFailure) {
        this(customerName, latestMessage, history, forceFailure, DemoLocale.PT_BR);
    }

    public QualificationRequest {
        locale = DemoLocale.normalize(locale);
    }
}
