package com.pulseops.identity.dto;

import com.pulseops.identity.domain.Role;
import com.pulseops.identity.domain.UserStatus;

/**
 * Admin request to update a user's role or status.
 */
public record UpdateUserRequest(
    Role role,
    UserStatus status
) {
}
