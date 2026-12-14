package com.pulseops.shared.exception;

/**
 * Thrown when an action is forbidden by policy or role restrictions (HTTP 403).
 */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
