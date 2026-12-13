package com.goalguard.backend.dto.request.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
    @NotBlank(message = "Mã đặt lại mật khẩu không được để trống")
    @Size(max = 255, message = "Mã đặt lại mật khẩu không được vượt quá 255 ký tự")
    String token,

    @NotBlank(message = "Mật khẩu mới không được để trống")
    String newPassword
) {
}
