package com.edmo360.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "Enter your email address") @Size(max = 160) String email,
        @NotBlank(message = "Enter your password") @Size(max = 72, message = "The password is too long") String password) {
}
