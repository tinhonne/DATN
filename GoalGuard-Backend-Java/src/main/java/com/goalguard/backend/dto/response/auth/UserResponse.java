package com.goalguard.backend.dto.response.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.sql.Timestamp;

public record UserResponse(long id, String email, String phone, String username, String role, String status, String image,
                @JsonProperty("created_at") Timestamp createdAt, @JsonProperty("updated_at") Timestamp updatedAt,
                @JsonProperty("image_qr") String imageQr, Integer age, String gender) {
}
