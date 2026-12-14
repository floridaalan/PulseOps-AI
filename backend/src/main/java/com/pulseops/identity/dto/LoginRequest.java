package com.pulseops.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Email/password login request payload.
 */
public record LoginRequest(
    @NotBlank(message = "Work email is required.")
    @Email(message = "Work email must be a valid email address.")
    String email,

    @NotBlank(message = "Password is required.")
    String password
) {
}
