package com.sentinel.core.telemetry;

import java.util.List;

/**
 * One page of telemetry query results, plus the total matching count so
 * the frontend can render pagination controls without a second
 * "how many total" request.
 */
public record TelemetryPage(List<TelemetryEvent> events, long totalCount, int page, int pageSize) {

    public int totalPages() {
        if (pageSize <= 0) return 0;
        return (int) Math.ceil((double) totalCount / pageSize);
    }
}
