package com.sentinel.backend.incident;

import com.sentinel.core.incident.Incident;

import java.time.Instant;
import java.util.List;

public record IncidentResponse(
        String id,
        String correlationKey,
        String title,
        String description,
        String severity,
        String status,
        String deviceId,
        String sensorId,
        String detectionSource,
        String assignee,
        Instant createdAt,
        Instant updatedAt,
        Instant resolvedAt,
        List<String> anomalyIds,
        List<String> eventIds,
        List<CommentResponse> comments,
        List<HistoryResponse> history
) {
    static IncidentResponse from(Incident incident) {
        return new IncidentResponse(incident.id().toString(), incident.correlationKey(), incident.title(),
                incident.description(), incident.severity().name(), incident.status().name(),
                incident.deviceId().toString(), incident.sensorId() == null ? null : incident.sensorId().toString(),
                incident.detectionSource(), incident.assignee(), incident.createdAt(), incident.updatedAt(),
                incident.resolvedAt(), incident.anomalyIds().stream().map(Object::toString).toList(),
                incident.eventIds().stream().map(Object::toString).toList(),
                incident.comments().stream().map(CommentResponse::from).toList(),
                incident.history().stream().map(HistoryResponse::from).toList());
    }

    public record CommentResponse(String id, String author, String message, Instant createdAt) {
        static CommentResponse from(Incident.Comment comment) {
            return new CommentResponse(comment.id(), comment.author(), comment.message(), comment.createdAt());
        }
    }

    public record HistoryResponse(String id, String action, String actor, String note, Instant occurredAt) {
        static HistoryResponse from(Incident.HistoryEntry history) {
            return new HistoryResponse(history.id(), history.action(), history.actor(), history.note(), history.occurredAt());
        }
    }
}
