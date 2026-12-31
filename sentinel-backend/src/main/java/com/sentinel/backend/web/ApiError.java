package com.sentinel.backend.web;

import java.time.Instant;
import java.util.List;

/**
 * Uniform error response shape returned by every Sentinel API error,
 * whether it originates from domain validation, a missing entity, an
 * illegal state transition, or request validation. Keeping one shape across
 * all error types is what "consistent response formats, validation and
 * error handling" (Section 8) means in practice — frontend error handling
 * does not need a different code path per exception type.
 */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<String> details
) {
    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(Instant.now(), status, error, message, path, List.of());
    }

    public static ApiError of(int status, String error, String message, String path, List<String> details) {
        return new ApiError(Instant.now(), status, error, message, path, details);
    }
}
