package com.goalguard.backend.dto.response.auth;

public record LoginResponse(UserResponse user, String token, boolean status) {
}
