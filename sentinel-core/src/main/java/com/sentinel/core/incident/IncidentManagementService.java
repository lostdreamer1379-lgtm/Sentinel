package com.sentinel.core.incident;

import com.sentinel.core.anomaly.Anomaly;
import com.sentinel.core.exception.EntityNotFoundException;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public final class IncidentManagementService {

    private final IncidentRepository incidentRepository;

    public IncidentManagementService(IncidentRepository incidentRepository) {
        this.incidentRepository = Objects.requireNonNull(incidentRepository, "incidentRepository must not be null");
    }

    public Incident recordAnomaly(Anomaly anomaly, Instant now) {
        Incident incident = incidentRepository.findByCorrelationKey(anomaly.correlationKey())
                .map(existing -> {
                    existing.recordAnomaly(anomaly, now);
                    return existing;
                })
                .orElseGet(() -> Incident.open(anomaly, titleFor(anomaly), now));
        return incidentRepository.save(incident);
    }

    public Incident getIncident(IncidentId id) {
        return findOrThrow(id);
    }

    public List<Incident> listIncidents(IncidentQuery query) {
        return incidentRepository.findAll(query);
    }

    public void deleteAllIncidents() {
        incidentRepository.deleteAll();
    }

    public Incident acknowledge(IncidentId id, String actor, Instant now) {
        Incident incident = findOrThrow(id);
        incident.acknowledge(actor, now);
        return incidentRepository.save(incident);
    }

    public Incident investigate(IncidentId id, String actor, Instant now) {
        Incident incident = findOrThrow(id);
        incident.investigate(actor, now);
        return incidentRepository.save(incident);
    }

    public Incident assign(IncidentId id, String actor, String assignee, Instant now) {
        Incident incident = findOrThrow(id);
        incident.assign(actor, assignee, now);
        return incidentRepository.save(incident);
    }

    public Incident addComment(IncidentId id, String author, String message, Instant now) {
        Incident incident = findOrThrow(id);
        incident.addComment(author, message, now);
        return incidentRepository.save(incident);
    }

    public Incident resolve(IncidentId id, String actor, String note, Instant now) {
        Incident incident = findOrThrow(id);
        incident.resolve(actor, note, now);
        return incidentRepository.save(incident);
    }

    public Incident reopen(IncidentId id, String actor, String note, Instant now) {
        Incident incident = findOrThrow(id);
        incident.reopen(actor, note, now);
        return incidentRepository.save(incident);
    }

    private Incident findOrThrow(IncidentId id) {
        return incidentRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Incident", id));
    }

    private String titleFor(Anomaly anomaly) {
        return anomaly.rule().name().replace('_', ' ') + " on "
                + (anomaly.sensorId() == null ? "device " + anomaly.deviceId() : "sensor " + anomaly.sensorId());
    }
}
