package com.sentinel.backend.security;

import java.time.Instant;
import java.util.UUID;

record AuditEventResponse(UUID id, String actor, String action, String resource, String outcome, Instant occurredAt) {
    static AuditEventResponse from(AuditEventEntity event) {
        return new AuditEventResponse(event.getId(), event.getActor(), event.getAction(),
                event.getResource(), event.getOutcome(), event.getOccurredAt());
    }
}
