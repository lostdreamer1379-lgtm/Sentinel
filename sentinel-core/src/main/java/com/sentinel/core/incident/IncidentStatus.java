package com.sentinel.core.incident;

public enum IncidentStatus {
    OPEN,
    ACKNOWLEDGED,
    INVESTIGATING,
    RESOLVED,
    REOPENED;

    public boolean isActive() {
        return this != RESOLVED;
    }
}
