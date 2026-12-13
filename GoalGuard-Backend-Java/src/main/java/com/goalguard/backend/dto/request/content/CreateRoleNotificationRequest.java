package com.goalguard.backend.dto.request.content;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateRoleNotificationRequest(
    @NotBlank(message = "Tiêu đề không được để trống")
    @Size(max = 255, message = "Tiêu đề không được vượt quá 255 ký tự")
    String title,

    @NotBlank(message = "Nội dung không được để trống")
    String content,

    @Size(max = 255, message = "Vai trò không được vượt quá 255 ký tự")
    String role
) {}
