package com.goalguard.backend.dto.request.auth;

import com.goalguard.backend.dto.request.CreateRequest;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record EmployeeWriteRequest(@NotBlank String username, @NotBlank @Email String email, @NotBlank(groups = CreateRequest.class) String password, String role, String status,
                     String employeeCode, @Positive Long userId) {
}
