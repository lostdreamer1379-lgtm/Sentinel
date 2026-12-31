package com.sentinel.core.exception;

/**
 * Thrown when a lookup by identifier (device, sensor, simulation, incident,
 * command...) finds nothing. Translated to HTTP 404 at the web layer.
 */
public class EntityNotFoundException extends DomainException {

    public EntityNotFoundException(String entityName, Object id) {
        super(entityName + " not found: " + id);
    }
}
