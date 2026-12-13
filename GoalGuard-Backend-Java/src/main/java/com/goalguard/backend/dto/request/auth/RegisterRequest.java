package com.goalguard.backend.dto.request.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record RegisterRequest(@NotBlank @Email String email, String phone, String username, @NotBlank String password, @NotBlank @Pattern(regexp = "isClient|isSeller") String role) {
}
