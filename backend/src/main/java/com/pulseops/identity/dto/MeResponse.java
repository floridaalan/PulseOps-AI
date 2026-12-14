package com.pulseops.identity.dto;

import com.pulseops.workspace.dto.WorkspaceDto;

/**
 * Current authenticated session summary returned by GET /api/v1/auth/me.
 */
public record MeResponse(
    UserDto user,
    WorkspaceDto workspace
) {
}
