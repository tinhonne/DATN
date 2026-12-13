package com.goalguard.backend.dto.request.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank(message = "Email không được để trống")
    @Email(message = "Email không đúng định dạng")
    @Size(max = 255, message = "Email không được vượt quá 255 ký tự")
    String email,

    @Size(max = 255, message = "Số điện thoại không được vượt quá 255 ký tự")
    String phone,

    @Size(max = 255, message = "Tên người dùng không được vượt quá 255 ký tự")
    String username,

    @NotBlank(message = "Mật khẩu không được để trống")
    String password,

    @NotBlank(message = "Vai trò không được để trống")
    @Pattern(regexp = "isClient|isSeller", message = "Vai trò không hợp lệ")
    String role
) {
}
