package com.sentinel.core.exception;

/**
 * Root of Sentinel's domain exception hierarchy.
 *
 * <p>Deliberately a checked-free {@link RuntimeException}: domain invariant
 * violations (an invalid threshold, an unknown device, a bad state
 * transition) are programming/data errors that calling code is rarely in a
 * position to recover from locally. They are instead translated into HTTP
 * error responses at the web layer (see {@code GlobalExceptionHandler} in
 * sentinel-backend), which is also why this class and its subclasses live in
 * sentinel-core and carry no framework dependency at all.</p>
 */
public abstract class DomainException extends RuntimeException {

    protected DomainException(String message) {
        super(message);
    }

    protected DomainException(String message, Throwable cause) {
        super(message, cause);
    }
}
