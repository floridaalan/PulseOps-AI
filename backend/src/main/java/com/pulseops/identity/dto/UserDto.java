package com.pulseops.identity.dto;

import com.pulseops.identity.domain.Role;
import com.pulseops.identity.domain.User;
import com.pulseops.identity.domain.UserStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * Safe public projection of a User (never includes passwordHash).
 */
public record UserDto(
    UUID id,
    String email,
    String fullName,
    String avatarInitials,
    Role role,
    UserStatus status,
    Instant lastLoginAt,
    Instant createdAt
) {
    public static UserDto from(User user) {
        return new UserDto(
            user.getId(),
            user.getEmail(),
            user.getFullName(),
            user.getAvatarInitials(),
            user.getRole(),
            user.getStatus(),
            user.getLastLoginAt(),
            user.getCreatedAt()
        );
    }
}
