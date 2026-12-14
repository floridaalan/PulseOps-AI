package com.pulseops.identity.web;

import com.pulseops.identity.dto.AuthResponse;
import com.pulseops.identity.dto.LoginRequest;
import com.pulseops.identity.dto.MeResponse;
import com.pulseops.identity.dto.RegisterRequest;
import com.pulseops.identity.security.UserPrincipal;
import com.pulseops.identity.service.AuthService;
import com.pulseops.identity.service.AuthSessionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for authentication, token rotation, logout, and current session inspection.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthSessionService authSessionService;

    public AuthController(AuthService authService, AuthSessionService authSessionService) {
        this.authService = authService;
        this.authSessionService = authSessionService;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthSessionService.SessionBundle bundle = authService.login(request);
        return ResponseEntity.ok()
            .header(HttpHeaders.SET_COOKIE, bundle.refreshCookie().toString())
            .body(bundle.response());
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthSessionService.SessionBundle bundle = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .header(HttpHeaders.SET_COOKIE, bundle.refreshCookie().toString())
            .body(bundle.response());
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
        @CookieValue(name = AuthSessionService.REFRESH_COOKIE_NAME, required = false) String refreshToken
    ) {
        AuthSessionService.SessionBundle bundle = authService.refresh(refreshToken);
        return ResponseEntity.ok()
            .header(HttpHeaders.SET_COOKIE, bundle.refreshCookie().toString())
            .body(bundle.response());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
        @CookieValue(name = AuthSessionService.REFRESH_COOKIE_NAME, required = false) String refreshToken
    ) {
        authService.logout(refreshToken);
        return ResponseEntity.noContent()
            .header(HttpHeaders.SET_COOKIE, authSessionService.clearRefreshCookie().toString())
            .build();
    }

    @GetMapping("/me")
    public MeResponse me(@AuthenticationPrincipal UserPrincipal principal) {
        return authService.me(principal);
    }
}
