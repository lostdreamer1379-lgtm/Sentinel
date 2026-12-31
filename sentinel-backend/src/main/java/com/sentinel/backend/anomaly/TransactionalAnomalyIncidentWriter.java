package com.sentinel.backend.anomaly;

import com.sentinel.core.anomaly.Anomaly;
import com.sentinel.core.incident.Incident;
import com.sentinel.core.incident.IncidentManagementService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
class TransactionalAnomalyIncidentWriter {
    private final IncidentManagementService incidents;

    TransactionalAnomalyIncidentWriter(IncidentManagementService incidents) {
        this.incidents = incidents;
    }

    @Transactional
    public Incident record(Anomaly anomaly, Instant detectedAt) {
        return incidents.recordAnomaly(anomaly, detectedAt);
    }
}
