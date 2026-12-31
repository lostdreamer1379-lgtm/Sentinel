package com.sentinel.backend.common;

import java.time.Instant;

/**
 * Response body for {@code GET /api/v1/status}. Distinct from Spring Boot
 * Actuator's {@code /actuator/health} (which reports infrastructure health —
 * is the datasource reachable, is the disk full) — this endpoint reports
 * product-level status the frontend displays directly, such as which
 * backend version and phase is running. Actuator stays mounted for
 * operational monitoring; this one is the contract the frontend depends on.
 */
public record PlatformStatusResponse(
        String product,
        String version,
        String phase,
        Instant serverTime
) {
}
