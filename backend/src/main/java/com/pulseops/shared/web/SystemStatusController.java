package com.pulseops.shared.web;

import com.pulseops.shared.config.PulseOpsProperties;
import com.pulseops.workspace.dto.WorkspaceDto;
import com.pulseops.workspace.service.WorkspaceService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public system capability endpoint backed by workspace_settings and active integration flags.
 */
@RestController
@RequestMapping("/api/v1/system")
public class SystemStatusController {

    private final PulseOpsProperties properties;
    private final WorkspaceService workspaceService;

    public SystemStatusController(PulseOpsProperties properties, WorkspaceService workspaceService) {
        this.properties = properties;
        this.workspaceService = workspaceService;
    }

    @GetMapping("/status")
    public Map<String, Object> getStatus() {
        WorkspaceDto workspace = workspaceService.getWorkspaceSummary();
        return Map.of(
            "status", "UP",
            "setupRequired", !workspace.setupCompleted(),
            "registrationEnabled", workspace.registrationEnabled(),
            "demoMode", properties.getDemo().isEnabled(),
            "workspace", Map.of(
                "name", workspace.name(),
                "environmentLabel", workspace.environmentLabel(),
                "regionLabel", workspace.regionLabel()
            ),
            "integrations", Map.of(
                "prometheusEnabled", properties.getIntegrations().getPrometheus().isEnabled(),
                "lokiEnabled", properties.getIntegrations().getLoki().isEnabled(),
                "aiEnabled", properties.getIntegrations().getAi().isEnabled()
            ),
            "oauthProviders", List.of()
        );
    }
}
