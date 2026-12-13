package com.goalguard.backend.dto.request.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.goalguard.backend.dto.request.CreateRequest;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record UserWriteRequest(
    @NotBlank(message = "Email không được để trống")
    @Email(message = "Email không đúng định dạng")
    @Size(max = 255, message = "Email không được vượt quá 255 ký tự")
    String email,

    @Size(max = 255, message = "Số điện thoại không được vượt quá 255 ký tự")
    String phone,

    @Size(max = 255, message = "Tên người dùng không được vượt quá 255 ký tự")
    String username,

    @NotBlank(message = "Mật khẩu không được để trống", groups = CreateRequest.class)
    String password,

    @Size(max = 255, message = "Vai trò không được vượt quá 255 ký tự")
    String role,

    @Size(max = 255, message = "Trạng thái không được vượt quá 255 ký tự")
    String status,

    @JsonProperty("image_qr")
    @Size(max = 255, message = "Ảnh QR không được vượt quá 255 ký tự")
    String imageQr,

    @PositiveOrZero(message = "Tuổi không được âm")
    Integer age,

    @Size(max = 20, message = "Giới tính không được vượt quá 20 ký tự")
    String gender
) {
}
