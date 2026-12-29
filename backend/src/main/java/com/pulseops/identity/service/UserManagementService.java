package com.pulseops.identity.service;

import com.pulseops.identity.domain.Role;
import com.pulseops.identity.domain.User;
import com.pulseops.identity.domain.UserStatus;
import com.pulseops.identity.dto.CreateUserRequest;
import com.pulseops.identity.dto.UpdateUserRequest;
import com.pulseops.identity.dto.UserDto;
import com.pulseops.identity.repository.RefreshTokenRepository;
import com.pulseops.identity.repository.UserRepository;
import com.pulseops.shared.exception.ConflictException;
import com.pulseops.shared.exception.ResourceNotFoundException;
import com.pulseops.workspace.service.WorkspaceService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Admin-only user provisioning and RBAC lifecycle management.
 */
@Service
public class UserManagementService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final WorkspaceService workspaceService;

    public UserManagementService(
        UserRepository userRepository,
        RefreshTokenRepository refreshTokenRepository,
        PasswordEncoder passwordEncoder,
        WorkspaceService workspaceService
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.workspaceService = workspaceService;
    }

    @Transactional(readOnly = true)
    public List<UserDto> listUsers() {
        return userRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
            .stream()
            .map(UserDto::from)
            .toList();
    }

    @Transactional
    public UserDto createUser(CreateUserRequest request) {
        String normalizedEmail = AuthSessionService.normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists.");
        }

        String trimmedName = request.fullName().trim();
        User user = new User(
            UUID.randomUUID(),
            normalizedEmail,
            trimmedName,
            passwordEncoder.encode(request.password()),
            request.role(),
            AuthSessionService.computeInitials(trimmedName)
        );
        return UserDto.from(userRepository.save(user));
    }

    @Transactional
    public UserDto updateUser(UUID userId, UpdateUserRequest request) {
        workspaceService.getSettingsForUpdate();

        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        Role targetRole = request.role() != null ? request.role() : user.getRole();
        UserStatus targetStatus = request.status() != null ? request.status() : user.getStatus();

        boolean wasActiveAdmin = user.getRole() == Role.ADMIN && user.getStatus() == UserStatus.ACTIVE;
        boolean willRemainActiveAdmin = targetRole == Role.ADMIN && targetStatus == UserStatus.ACTIVE;

        if (wasActiveAdmin && !willRemainActiveAdmin) {
            long activeAdmins = userRepository.countByRoleAndStatus(Role.ADMIN, UserStatus.ACTIVE);
            if (activeAdmins <= 1) {
                throw new ConflictException("Cannot demote or disable the last active administrator.");
            }
        }

        user.setRole(targetRole);
        user.setStatus(targetStatus);
        User saved = userRepository.save(user);

        if (targetStatus == UserStatus.DISABLED) {
            refreshTokenRepository.revokeAllActiveByUserId(saved.getId(), Instant.now());
        }

        return UserDto.from(saved);
    }
}
