package com.pulseops.workspace.dto;

import java.time.Instant;

/**
 * Public/shared summary of the installation workspace configuration.
 */
public record WorkspaceDto(
    String name,
    String environmentLabel,
    String regionLabel,
    boolean setupCompleted,
    boolean registrationEnabled,
    Instant setupCompletedAt
) {
}
