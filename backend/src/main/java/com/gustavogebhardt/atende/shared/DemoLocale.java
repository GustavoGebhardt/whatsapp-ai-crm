package com.gustavogebhardt.atende.shared;

public final class DemoLocale {

    public static final String PT_BR = "pt-BR";
    public static final String EN = "en";

    private DemoLocale() {
    }

    public static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return PT_BR;
        }
        String trimmed = value.trim();
        if (trimmed.regionMatches(true, 0, "en", 0, 2)) {
            return EN;
        }
        return PT_BR;
    }

    public static boolean english(String value) {
        return EN.equals(normalize(value));
    }

    public static String firstPresent(String... candidates) {
        if (candidates == null) {
            return PT_BR;
        }
        for (String candidate : candidates) {
            if (candidate != null && !candidate.isBlank()) {
                return normalize(candidate);
            }
        }
        return PT_BR;
    }
}
