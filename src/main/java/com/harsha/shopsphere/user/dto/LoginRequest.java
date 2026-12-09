package com.harsha.shopsphere.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Email must be a valid address")
        String email,

        // No length rules here: registration enforces them, login only compares.
        @NotBlank(message = "Password is required")
        String password
) {
}