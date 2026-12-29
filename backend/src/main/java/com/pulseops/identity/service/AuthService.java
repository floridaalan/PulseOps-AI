package com.pulseops.identity.service;

import com.pulseops.identity.domain.RefreshToken;
import com.pulseops.identity.domain.Role;
import com.pulseops.identity.domain.User;
import com.pulseops.identity.domain.UserStatus;
import com.pulseops.identity.dto.LoginRequest;
import com.pulseops.identity.dto.MeResponse;
import com.pulseops.identity.dto.RegisterRequest;
import com.pulseops.identity.dto.UserDto;
import com.pulseops.identity.repository.RefreshTokenRepository;
import com.pulseops.identity.repository.UserRepository;
import com.pulseops.identity.security.JwtService;
import com.pulseops.identity.security.UserPrincipal;
import com.pulseops.shared.exception.ConflictException;
import com.pulseops.shared.exception.ForbiddenException;
import com.pulseops.shared.exception.UnauthorizedException;
import com.pulseops.workspace.dto.WorkspaceDto;
import com.pulseops.workspace.service.WorkspaceService;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles credential login, conditional self-registration, rotating refresh tokens, and logout.
 */
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final WorkspaceService workspaceService;
    private final JwtService jwtService;
    private final AuthSessionService authSessionService;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
        AuthenticationManager authenticationManager,
        UserRepository userRepository,
        RefreshTokenRepository refreshTokenRepository,
        WorkspaceService workspaceService,
        JwtService jwtService,
        AuthSessionService authSessionService,
        PasswordEncoder passwordEncoder
    ) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.workspaceService = workspaceService;
        this.jwtService = jwtService;
        this.authSessionService = authSessionService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public AuthSessionService.SessionBundle login(LoginRequest request) {
        String normalizedEmail = AuthSessionService.normalizeEmail(request.email());
        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
            .orElseThrow(() -> new UnauthorizedException("Invalid authentication credentials."));
        user.setLastLoginAt(Instant.now());
        User saved = userRepository.save(user);

        WorkspaceDto workspace = workspaceService.getWorkspaceSummary();
        return authSessionService.issueSession(saved, workspace);
    }

    @Transactional
    public AuthSessionService.SessionBundle register(RegisterRequest request) {
        if (!workspaceService.isSetupCompleted()) {
            throw new ConflictException("Initial administrator setup must be completed before registration.");
        }
        if (!workspaceService.isRegistrationEnabled()) {
            throw new ForbiddenException("Public registration is disabled by workspace policy.");
        }

        String normalizedEmail = AuthSessionService.normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists.");
        }

        String trimmedName = request.fullName().trim();
        User newUser = new User(
            UUID.randomUUID(),
            normalizedEmail,
            trimmedName,
            passwordEncoder.encode(request.password()),
            Role.VIEWER,
            AuthSessionService.computeInitials(trimmedName)
        );
        newUser.setLastLoginAt(Instant.now());
        User saved = userRepository.save(newUser);

        WorkspaceDto workspace = workspaceService.getWorkspaceSummary();
        return authSessionService.issueSession(saved, workspace);
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthSessionService.SessionBundle refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedException("Refresh token is missing.");
        }

        String tokenHash = jwtService.hashRefreshToken(rawRefreshToken.trim());
        RefreshToken existing = refreshTokenRepository.findByTokenHashForUpdate(tokenHash)
            .orElseThrow(() -> new UnauthorizedException("Invalid refresh token."));

        Instant now = Instant.now();
        User user = existing.getUser();

        if (existing.getRevokedAt() != null) {
            // Replay of a rotated/revoked token invalidates all active sessions for that user.
            refreshTokenRepository.revokeAllActiveByUserId(user.getId(), now);
            throw new UnauthorizedException("Refresh token has already been revoked.");
        }
        if (!existing.getExpiresAt().isAfter(now)) {
            existing.setRevokedAt(now);
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException("Refresh token has expired.");
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            existing.setRevokedAt(now);
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException("User account is disabled.");
        }

        existing.setRevokedAt(now);
        refreshTokenRepository.save(existing);

        WorkspaceDto workspace = workspaceService.getWorkspaceSummary();
        return authSessionService.issueSession(user, workspace);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        String tokenHash = jwtService.hashRefreshToken(rawRefreshToken.trim());
        refreshTokenRepository.findByTokenHash(tokenHash).ifPresent(token -> {
            if (token.getRevokedAt() == null) {
                token.setRevokedAt(Instant.now());
                refreshTokenRepository.save(token);
            }
        });
    }

    @Transactional(readOnly = true)
    public MeResponse me(UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
            .orElseThrow(() -> new UnauthorizedException("Authenticated user no longer exists."));
        WorkspaceDto workspace = workspaceService.getWorkspaceSummary();
        return new MeResponse(UserDto.from(user), workspace);
    }
}
