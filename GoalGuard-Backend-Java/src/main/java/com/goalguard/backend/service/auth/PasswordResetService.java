package com.goalguard.backend.service.auth;

public interface PasswordResetService {
    String createToken(long userId);

    void removeToken(String token);

    boolean consumeToken(String token, String newPassword);
}
