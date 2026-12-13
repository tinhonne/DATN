package com.goalguard.backend.dto.request.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.goalguard.backend.dto.request.CreateRequest;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;

public record UserWriteRequest(@NotBlank @Email String email, String phone, String username, @NotBlank(groups = CreateRequest.class) String password, String role, String status,
                 @JsonProperty("image_qr") String imageQr, @PositiveOrZero Integer age, String gender) {
}
