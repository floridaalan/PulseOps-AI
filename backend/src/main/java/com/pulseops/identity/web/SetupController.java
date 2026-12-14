package com.pulseops.identity.web;

import com.pulseops.identity.dto.AuthResponse;
import com.pulseops.identity.dto.SetupAdminRequest;
import com.pulseops.identity.service.AuthSessionService;
import com.pulseops.identity.service.SetupService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * One-time installation setup controller for creating the initial ADMIN account.
 */
@RestController
@RequestMapping("/api/v1/setup")
public class SetupController {

    private final SetupService setupService;

    public SetupController(SetupService setupService) {
        this.setupService = setupService;
    }

    @PostMapping("/admin")
    public ResponseEntity<AuthResponse> setupFirstAdmin(@Valid @RequestBody SetupAdminRequest request) {
        AuthSessionService.SessionBundle bundle = setupService.initializeFirstAdmin(request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .header(HttpHeaders.SET_COOKIE, bundle.refreshCookie().toString())
            .body(bundle.response());
    }
}
