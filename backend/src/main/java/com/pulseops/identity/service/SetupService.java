package com.pulseops.identity.service;

import com.pulseops.identity.domain.Role;
import com.pulseops.identity.domain.User;
import com.pulseops.identity.dto.SetupAdminRequest;
import com.pulseops.identity.repository.UserRepository;
import com.pulseops.shared.exception.ConflictException;
import com.pulseops.workspace.domain.WorkspaceSettings;
import com.pulseops.workspace.dto.WorkspaceDto;
import com.pulseops.workspace.service.WorkspaceService;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Performs atomic, one-time initialization of the first workspace administrator.
 */
@Service
public class SetupService {

    private final WorkspaceService workspaceService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthSessionService authSessionService;

    public SetupService(
        WorkspaceService workspaceService,
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        AuthSessionService authSessionService
    ) {
        this.workspaceService = workspaceService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authSessionService = authSessionService;
    }

    @Transactional
    public AuthSessionService.SessionBundle initializeFirstAdmin(SetupAdminRequest request) {
        // Lock the singleton workspace_settings row to serialize concurrent setup attempts.
        WorkspaceSettings settings = workspaceService.getSettingsForUpdate();

        if (settings.isSetupCompleted() || userRepository.count() > 0) {
            throw new ConflictException("Initial administrator setup has already been completed.");
        }

        String normalizedEmail = AuthSessionService.normalizeEmail(request.email());
        String trimmedName = request.fullName().trim();

        User admin = new User(
            UUID.randomUUID(),
            normalizedEmail,
            trimmedName,
            passwordEncoder.encode(request.password()),
            Role.ADMIN,
            AuthSessionService.computeInitials(trimmedName)
        );
        admin.setLastLoginAt(Instant.now());
        User savedAdmin = userRepository.save(admin);

        WorkspaceDto workspace = workspaceService.markSetupCompleted(
            settings,
            request.workspaceName(),
            request.environmentLabel(),
            request.regionLabel()
        );

        return authSessionService.issueSession(savedAdmin, workspace);
    }
}
