package com.pulseops.workspace.service;

import com.pulseops.shared.config.PulseOpsProperties;
import com.pulseops.shared.exception.ResourceNotFoundException;
import com.pulseops.workspace.domain.WorkspaceSettings;
import com.pulseops.workspace.dto.UpdateWorkspaceRequest;
import com.pulseops.workspace.dto.WorkspaceDto;
import com.pulseops.workspace.repository.WorkspaceSettingsRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages the single independent workspace configuration for this installation.
 */
@Service
public class WorkspaceService {

    private final WorkspaceSettingsRepository repository;
    private final PulseOpsProperties properties;

    public WorkspaceService(WorkspaceSettingsRepository repository, PulseOpsProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public WorkspaceSettings getSettings() {
        return repository.findById(WorkspaceSettingsRepository.SINGLETON_ID)
            .orElseThrow(() -> new ResourceNotFoundException("Workspace settings row is missing."));
    }

    @Transactional
    public WorkspaceSettings getSettingsForUpdate() {
        return repository.findByIdForUpdate(WorkspaceSettingsRepository.SINGLETON_ID)
            .orElseThrow(() -> new ResourceNotFoundException("Workspace settings row is missing."));
    }

    @Transactional(readOnly = true)
    public WorkspaceDto getWorkspaceSummary() {
        return toDto(getSettings());
    }

    @Transactional(readOnly = true)
    public boolean isSetupCompleted() {
        return getSettings().isSetupCompleted();
    }

    @Transactional(readOnly = true)
    public boolean isRegistrationEnabled() {
        return getSettings().isRegistrationEnabled() || properties.getAuth().isRegistrationEnabled();
    }

    @Transactional
    public WorkspaceDto markSetupCompleted(
        WorkspaceSettings settings,
        String workspaceName,
        String environmentLabel,
        String regionLabel
    ) {
        if (workspaceName != null && !workspaceName.isBlank()) {
            settings.setName(workspaceName.trim());
        }
        if (environmentLabel != null && !environmentLabel.isBlank()) {
            settings.setEnvironmentLabel(environmentLabel.trim());
        }
        if (regionLabel != null && !regionLabel.isBlank()) {
            settings.setRegionLabel(regionLabel.trim());
        }
        settings.setSetupCompleted(true);
        settings.setSetupCompletedAt(Instant.now());
        settings.setUpdatedAt(Instant.now());
        return toDto(repository.save(settings));
    }

    @Transactional
    public WorkspaceDto updateWorkspace(UpdateWorkspaceRequest request) {
        WorkspaceSettings settings = getSettingsForUpdate();
        if (request.name() != null && !request.name().isBlank()) {
            settings.setName(request.name().trim());
        }
        if (request.environmentLabel() != null && !request.environmentLabel().isBlank()) {
            settings.setEnvironmentLabel(request.environmentLabel().trim());
        }
        if (request.regionLabel() != null && !request.regionLabel().isBlank()) {
            settings.setRegionLabel(request.regionLabel().trim());
        }
        if (request.registrationEnabled() != null) {
            settings.setRegistrationEnabled(request.registrationEnabled());
        }
        settings.setUpdatedAt(Instant.now());
        return toDto(repository.save(settings));
    }

    public WorkspaceDto toDto(WorkspaceSettings s) {
        return new WorkspaceDto(
            s.getName(),
            s.getEnvironmentLabel(),
            s.getRegionLabel(),
            s.isSetupCompleted(),
            s.isRegistrationEnabled() || properties.getAuth().isRegistrationEnabled(),
            s.getSetupCompletedAt()
        );
    }
}
