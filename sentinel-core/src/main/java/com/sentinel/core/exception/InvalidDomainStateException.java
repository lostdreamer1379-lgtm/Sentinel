package com.sentinel.core.exception;

/**
 * Thrown when an operation would leave an aggregate (a {@code Device} and
 * its {@code Sensor}s, for example) in a state that violates a domain
 * invariant — e.g. a sensor whose warning threshold is lower than its
 * critical threshold is set the wrong way round, or a device name that is
 * blank. These are caught at the web layer and translated to HTTP 400.
 */
public class InvalidDomainStateException extends DomainException {

    public InvalidDomainStateException(String message) {
        super(message);
    }
}
