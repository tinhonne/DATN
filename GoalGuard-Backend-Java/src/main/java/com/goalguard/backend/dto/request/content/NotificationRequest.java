package com.goalguard.backend.dto.request.content;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record NotificationRequest(
    @NotBlank(message = "Tiêu đề không được để trống")
    @Size(max = 255, message = "Tiêu đề không được vượt quá 255 ký tự")
    String title,

    @NotBlank(message = "Nội dung không được để trống")
    String content,

    @Size(max = 255, message = "Vai trò không được vượt quá 255 ký tự")
    String role,

    List<@NotBlank(message = "Email không được để trống") @Email(message = "Email không đúng định dạng") String> emails
) {}
