package com.pulseops.shared.exception;

/**
 * Thrown when a requested entity cannot be found (HTTP 404).
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
