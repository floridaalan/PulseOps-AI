package com.pulseops.shared.exception;

/**
 * Thrown when authentication fails or credentials/tokens are invalid or expired (HTTP 401).
 */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
