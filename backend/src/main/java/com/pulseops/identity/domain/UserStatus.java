package com.pulseops.identity.domain;

/**
 * Account lifecycle status. Disabled users cannot log in or use existing tokens.
 */
public enum UserStatus {
    ACTIVE,
    DISABLED
}
