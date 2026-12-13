package com.goalguard.backend.dto.request.content;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record NotificationRequest(@NotBlank String title, @NotBlank String content, String role, List<@NotBlank @Email String> emails) {}
