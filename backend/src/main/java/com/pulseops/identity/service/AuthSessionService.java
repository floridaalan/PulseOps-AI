package com.pulseops.identity.service;

import com.pulseops.identity.domain.RefreshToken;
import com.pulseops.identity.domain.User;
import com.pulseops.identity.dto.AuthResponse;
import com.pulseops.identity.dto.UserDto;
import com.pulseops.identity.repository.RefreshTokenRepository;
import com.pulseops.identity.security.JwtService;
import com.pulseops.shared.config.PulseOpsProperties;
import com.pulseops.workspace.dto.WorkspaceDto;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Shared helper for issuing JWT access tokens, rotating refresh cookies, and computing user initials.
 */
@Service
public class AuthSessionService {

    public static final String REFRESH_COOKIE_NAME = "pulseops_refresh";
    private static final String REFRESH_COOKIE_PATH = "/api/v1/auth";

    private final JwtService jwtService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PulseOpsProperties properties;

    public AuthSessionService(
        JwtService jwtService,
        RefreshTokenRepository refreshTokenRepository,
        PulseOpsProperties properties
    ) {
        this.jwtService = jwtService;
        this.refreshTokenRepository = refreshTokenRepository;
        this.properties = properties;
    }

    @Transactional
    public SessionBundle issueSession(User user, WorkspaceDto workspace) {
        String accessToken = jwtService.generateAccessToken(user);
        String rawRefreshToken = jwtService.generateOpaqueRefreshToken();
        String tokenHash = jwtService.hashRefreshToken(rawRefreshToken);

        RefreshToken entity = new RefreshToken(
            UUID.randomUUID(),
            user,
            tokenHash,
            Instant.now().plusSeconds(jwtService.getRefreshTtlSeconds())
        );
        refreshTokenRepository.save(entity);

        ResponseCookie cookie = buildRefreshCookie(rawRefreshToken, jwtService.getRefreshTtlSeconds());
        AuthResponse body = new AuthResponse(
            accessToken,
            "Bearer",
            jwtService.getAccessTtlSeconds(),
            UserDto.from(user),
            workspace
        );
        return new SessionBundle(body, cookie);
    }

    public ResponseCookie clearRefreshCookie() {
        return buildRefreshCookie("", 0);
    }

    private ResponseCookie buildRefreshCookie(String value, long maxAgeSeconds) {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, value)
            .httpOnly(true)
            .secure(properties.getAuth().isCookieSecure())
            .sameSite("Lax")
            .path(REFRESH_COOKIE_PATH)
            .maxAge(maxAgeSeconds)
            .build();
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public static String computeInitials(String fullName) {
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) {
            return "U";
        }
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        }
        String first = parts[0].substring(0, 1);
        String last = parts[parts.length - 1].substring(0, 1);
        return (first + last).toUpperCase(Locale.ROOT);
    }

    public record SessionBundle(AuthResponse response, ResponseCookie refreshCookie) {
    }
}
