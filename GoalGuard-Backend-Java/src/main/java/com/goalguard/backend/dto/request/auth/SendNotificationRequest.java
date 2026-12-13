package com.goalguard.backend.dto.request.auth;

import jakarta.validation.constraints.NotBlank;

public record SendNotificationRequest(@NotBlank String title, @NotBlank String content, String role) {
}
