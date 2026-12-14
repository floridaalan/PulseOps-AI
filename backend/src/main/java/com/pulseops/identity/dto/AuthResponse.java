package com.pulseops.identity.dto;

import com.pulseops.workspace.dto.WorkspaceDto;

/**
 * Response returned on setup completion, login, registration, and token refresh.
 */
public record AuthResponse(
    String accessToken,
    String tokenType,
    long expiresInSeconds,
    UserDto user,
    WorkspaceDto workspace
) {
}
