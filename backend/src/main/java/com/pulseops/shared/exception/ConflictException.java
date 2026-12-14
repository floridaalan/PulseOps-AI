package com.pulseops.shared.exception;

/**
 * Thrown when an operation conflicts with current resource or system state (HTTP 409).
 */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
