package com.sentinel.backend.analytics;

import com.sentinel.core.exception.InvalidDomainStateException;

import java.time.Duration;

enum AnalyticsWindow {
    DAY("24h", Duration.ofDays(1), "hour"),
    WEEK("7d", Duration.ofDays(7), "day"),
    MONTH("30d", Duration.ofDays(30), "day");

    private final String value;
    private final Duration duration;
    private final String bucket;

    AnalyticsWindow(String value, Duration duration, String bucket) {
        this.value = value;
        this.duration = duration;
        this.bucket = bucket;
    }

    String value() { return value; }
    Duration duration() { return duration; }
    String bucket() { return bucket; }

    static AnalyticsWindow parse(String value) {
        for (AnalyticsWindow window : values()) {
            if (window.value.equalsIgnoreCase(value)) {
                return window;
            }
        }
        throw new InvalidDomainStateException("Analytics window must be one of 24h, 7d, or 30d");
    }
}
