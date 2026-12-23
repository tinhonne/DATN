package com.goalguard.backend.dto.request.content;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import java.util.List;

public record CreateRoleNotificationRequest(
    @NotBlank(message = "Tiêu đề không được để trống")
    @Size(max = 255, message = "Tiêu đề không được vượt quá 255 ký tự")
    String title,

    @NotBlank(message = "Nội dung không được để trống")
    @Size(max = 10000, message = "Nội dung không vượt quá 10000 ký tự")
    String content,

    @Size(max = 255, message = "Vai trò không được vượt quá 255 ký tự")
    String role,
    @Pattern(regexp = "SYSTEM|PROMOTION|TOURNAMENT|CUSTOM_NOTI", message = "Loại thông báo không hợp lệ")
    String type,

    @Size(max = 3, message = "Chỉ có thể chọn tối đa 3 vai trò")
    List<@NotBlank String> roles,

    List<@NotNull @Positive Long> userIds,

    @Size(max = 100, message = "Tên loại thông báo không được vượt quá 100 ký tự")
    String customTypeName
) {}
