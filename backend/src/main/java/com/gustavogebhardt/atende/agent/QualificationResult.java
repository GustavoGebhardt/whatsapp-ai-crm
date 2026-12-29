package com.gustavogebhardt.atende.agent;

public record QualificationResult(
        String intent,
        String budget,
        String timeline,
        int score,
        String summary,
        String reply,
        boolean complete,
        String source
) {
}
