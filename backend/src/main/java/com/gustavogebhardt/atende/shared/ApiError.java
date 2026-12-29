package com.gustavogebhardt.atende.shared;

import java.time.Instant;
import java.util.List;

public record ApiError(
        String code,
        String message,
        Instant timestamp,
        List<FieldViolation> details
) {
    public record FieldViolation(String field, String message) {
    }

    public static ApiError of(String code, String message) {
        return new ApiError(code, message, Instant.now(), List.of());
    }

    public static ApiError of(String code, String message, List<FieldViolation> details) {
        return new ApiError(code, message, Instant.now(), details);
    }
}
