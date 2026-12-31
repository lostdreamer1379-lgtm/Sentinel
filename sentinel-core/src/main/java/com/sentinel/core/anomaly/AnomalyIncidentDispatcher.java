package com.sentinel.core.anomaly;

import java.time.Instant;

@FunctionalInterface
public interface AnomalyIncidentDispatcher {
    void dispatch(Anomaly anomaly, Instant detectedAt);
}
