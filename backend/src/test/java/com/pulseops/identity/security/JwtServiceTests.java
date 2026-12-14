package com.pulseops.identity.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pulseops.identity.domain.Role;
import com.pulseops.identity.domain.User;
import com.pulseops.shared.config.PulseOpsProperties;
import io.jsonwebtoken.JwtException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtServiceTests {

    private PulseOpsProperties propsWithSecret(String secret) {
        PulseOpsProperties props = new PulseOpsProperties();
        props.getAuth().setJwtSecret(secret);
        props.getAuth().setAccessTtlSeconds(900);
        props.getAuth().setRefreshTtlSeconds(604800);
        return props;
    }

    @Test
    void generatesAndParsesValidAccessToken() {
        JwtService jwtService = new JwtService(propsWithSecret("0123456789abcdef0123456789abcdef"));
        UUID userId = UUID.randomUUID();
        User user = new User(userId, "elena@pulseops.io", "Elena Vance", "$2a$12$hash", Role.ADMIN, "EV");

        String token = jwtService.generateAccessToken(user);
        JwtService.JwtClaims claims = jwtService.parseAccessToken(token);

        assertThat(claims.userId()).isEqualTo(userId);
        assertThat(claims.email()).isEqualTo("elena@pulseops.io");
        assertThat(claims.role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void rejectsTamperedTokenSignature() {
        JwtService jwtService = new JwtService(propsWithSecret("0123456789abcdef0123456789abcdef"));
        User user = new User(UUID.randomUUID(), "elena@pulseops.io", "Elena Vance", "$2a$12$hash", Role.ENGINEER, "EV");

        String token = jwtService.generateAccessToken(user);
        String tampered = token.substring(0, token.length() - 4) + "AAAA";

        assertThatThrownBy(() -> jwtService.parseAccessToken(tampered))
            .isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsWeakJwtSecretUnder32Bytes() {
        assertThatThrownBy(() -> new JwtService(propsWithSecret("too-short-secret")))
            .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void hashesRefreshTokensDeterministicallyWithSha256() {
        JwtService jwtService = new JwtService(propsWithSecret("0123456789abcdef0123456789abcdef"));
        String raw = jwtService.generateOpaqueRefreshToken();
        String hash1 = jwtService.hashRefreshToken(raw);
        String hash2 = jwtService.hashRefreshToken(raw);

        assertThat(raw).isNotBlank();
        assertThat(hash1).hasSize(64).isEqualTo(hash2).isNotEqualTo(raw);
    }
}
