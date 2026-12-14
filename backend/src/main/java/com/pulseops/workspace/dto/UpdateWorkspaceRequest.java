package com.pulseops.workspace.dto;

import jakarta.validation.constraints.Size;

/**
 * Admin request to update installation workspace metadata or registration policy.
 */
public record UpdateWorkspaceRequest(
    @Size(min = 2, max = 120, message = "Workspace name must be between 2 and 120 characters.")
    String name,

    @Size(min = 2, max = 60, message = "Environment label must be between 2 and 60 characters.")
    String environmentLabel,

    @Size(min = 2, max = 60, message = "Region label must be between 2 and 60 characters.")
    String regionLabel,

    Boolean registrationEnabled
) {
}
