package com.sentinel.backend.telemetry;

import com.sentinel.core.telemetry.TelemetryPage;

import java.util.List;

/** API response shape for a page of telemetry query results. */
public record TelemetryPageResponse(
        List<TelemetryEventResponse> events,
        long totalCount,
        int totalPages,
        int page,
        int pageSize
) {
    static TelemetryPageResponse from(TelemetryPage page) {
        return new TelemetryPageResponse(
                page.events().stream().map(TelemetryEventResponse::from).toList(),
                page.totalCount(),
                page.totalPages(),
                page.page(),
                page.pageSize());
    }
}
