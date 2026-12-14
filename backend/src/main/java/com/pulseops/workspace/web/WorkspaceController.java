package com.pulseops.workspace.web;

import com.pulseops.workspace.dto.UpdateWorkspaceRequest;
import com.pulseops.workspace.dto.WorkspaceDto;
import com.pulseops.workspace.service.WorkspaceService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for reading and updating installation workspace settings.
 */
@RestController
@RequestMapping("/api/v1/workspace")
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    public WorkspaceController(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @GetMapping
    public WorkspaceDto getWorkspace() {
        return workspaceService.getWorkspaceSummary();
    }

    @PatchMapping
    @PreAuthorize("hasRole('ADMIN')")
    public WorkspaceDto updateWorkspace(@Valid @RequestBody UpdateWorkspaceRequest request) {
        return workspaceService.updateWorkspace(request);
    }
}
