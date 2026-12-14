package com.pulseops.identity.service;

import com.pulseops.identity.dto.SetupAdminRequest;
import com.pulseops.shared.config.PulseOpsProperties;
import com.pulseops.shared.exception.ConflictException;
import com.pulseops.workspace.service.WorkspaceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Optional headless bootstrapper for CI/automated deployments when
 * PULSEOPS_BOOTSTRAP_ADMIN_EMAIL and PULSEOPS_BOOTSTRAP_ADMIN_PASSWORD are provided.
 * Ignored permanently once setup_completed is true.
 */
@Component
@Order(10)
public class BootstrapAdminRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminRunner.class);

    private final PulseOpsProperties properties;
    private final WorkspaceService workspaceService;
    private final SetupService setupService;

    public BootstrapAdminRunner(
        PulseOpsProperties properties,
        WorkspaceService workspaceService,
        SetupService setupService
    ) {
        this.properties = properties;
        this.workspaceService = workspaceService;
        this.setupService = setupService;
    }

    @Override
    public void run(ApplicationArguments args) {
        String email = properties.getBootstrap().getAdminEmail();
        String password = properties.getBootstrap().getAdminPassword();
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return;
        }
        if (workspaceService.isSetupCompleted()) {
            return;
        }
        if (password.length() < 12) {
            throw new IllegalStateException("PULSEOPS_BOOTSTRAP_ADMIN_PASSWORD must be at least 12 characters.");
        }

        try {
            setupService.initializeFirstAdmin(new SetupAdminRequest(
                "Workspace Admin",
                email,
                password,
                null,
                null,
                null
            ));
            log.info("Headless first-administrator bootstrap completed for configured email.");
        } catch (ConflictException ex) {
            log.debug("Skipping headless admin bootstrap: setup already completed.");
        }
    }
}
