package com.goalguard.backend.dto.request.auth;

import com.fasterxml.jackson.annotation.JsonProperty;

public record UserWriteRequest(String email, String phone, String username, String password, String role, String status,
                 @JsonProperty("image_qr") String imageQr, Integer age, String gender) {
}
