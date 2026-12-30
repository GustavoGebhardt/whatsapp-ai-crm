package com.gustavogebhardt.atende.agent;

public record QualificationResult(
        String intent,
        String budget,
        String timeline,
        int score,
        String summary,
        String reply,
        boolean complete,
        /** The customer asked to talk to a person, which ends the AI's part whatever it has learned. */
        boolean personRequested,
        String source
) {
}
