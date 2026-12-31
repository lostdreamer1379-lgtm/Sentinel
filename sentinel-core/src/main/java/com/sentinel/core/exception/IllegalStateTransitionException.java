package com.sentinel.core.exception;

/**
 * Thrown when code attempts to move an explicit domain state machine (a
 * {@code Simulation}'s CREATED/RUNNING/PAUSED/STOPPED/FAILED lifecycle in
 * Phase 3, an {@code Incident}'s OPEN/ACKNOWLEDGED/... lifecycle in Phase 5,
 * or a {@code Device}'s enable/disable/archive transitions here in Phase 2)
 * through a transition that is not allowed from its current state. Keeping
 * this as one shared exception type means every state machine in the system
 * reports illegal transitions the same way, which the web layer maps to a
 * single consistent HTTP 409 Conflict handler.
 */
public class IllegalStateTransitionException extends DomainException {

    public IllegalStateTransitionException(String entityName, Enum<?> from, Enum<?> to) {
        super("Cannot transition " + entityName + " from " + from + " to " + to);
    }

    public IllegalStateTransitionException(String message) {
        super(message);
    }
}
