package com.goalguard.backend.dto.request.auth;

import com.goalguard.backend.dto.request.CreateRequest;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record EmployeeWriteRequest(
    @NotBlank(message = "Tên người dùng không được để trống")
    @Size(max = 255, message = "Tên người dùng không được vượt quá 255 ký tự")
    String username,

    @NotBlank(message = "Email không được để trống")
    @Email(message = "Email không đúng định dạng")
    @Size(max = 255, message = "Email không được vượt quá 255 ký tự")
    String email,

    @NotBlank(message = "Mật khẩu không được để trống", groups = CreateRequest.class)
    String password,

    @Size(max = 255, message = "Vai trò không được vượt quá 255 ký tự")
    String role,

    @Size(max = 255, message = "Trạng thái không được vượt quá 255 ký tự")
    String status,

    @Size(max = 255, message = "Mã nhân viên không được vượt quá 255 ký tự")
    String employeeCode,

    @Positive(message = "Mã người dùng phải lớn hơn 0")
    Long userId
) {
}
