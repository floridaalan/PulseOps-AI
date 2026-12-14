package com.pulseops.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Self-registration payload (active only when workspace registration policy permits it).
 */
public record RegisterRequest(
    @NotBlank(message = "Full name is required.")
    @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters.")
    String fullName,

    @NotBlank(message = "Work email is required.")
    @Email(message = "Work email must be a valid email address.")
    @Size(max = 255, message = "Email must not exceed 255 characters.")
    String email,

    @NotBlank(message = "Password is required.")
    @Size(min = 12, max = 128, message = "Password must be between 12 and 128 characters.")
    String password
) {
}
