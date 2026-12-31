package com.sentinel.backend.security;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_events")
class AuditEventEntity {
    @Id
    private UUID id;

    private String actor;
    private String action;
    private String resource;
    private String outcome;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected AuditEventEntity() {
    }

    AuditEventEntity(String actor, String action, String resource, String outcome) {
        this.id = UUID.randomUUID();
        this.actor = actor;
        this.action = action;
        this.resource = resource;
        this.outcome = outcome;
        this.occurredAt = Instant.now();
    }

    UUID getId() { return id; }
    String getActor() { return actor; }
    String getAction() { return action; }
    String getResource() { return resource; }
    String getOutcome() { return outcome; }
    Instant getOccurredAt() { return occurredAt; }
}
