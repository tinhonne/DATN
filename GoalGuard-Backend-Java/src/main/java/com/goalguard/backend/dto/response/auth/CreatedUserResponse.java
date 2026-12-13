package com.goalguard.backend.dto.response.auth;

public record CreatedUserResponse(long id, String email, String phone, String username, String role, String status,
                   Integer age, String gender) {
}
