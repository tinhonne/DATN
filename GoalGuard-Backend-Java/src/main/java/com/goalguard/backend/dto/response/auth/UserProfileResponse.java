package com.goalguard.backend.dto.response.auth;

public record UserProfileResponse(UserResponse user, long iat, long exp) {
}
