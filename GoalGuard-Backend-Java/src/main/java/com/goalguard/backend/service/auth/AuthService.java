package com.goalguard.backend.service.auth;

import com.goalguard.backend.dto.request.auth.RegisterRequest;
import com.goalguard.backend.dto.request.auth.LoginRequest;
import com.goalguard.backend.dto.request.auth.ForgotPasswordRequest;
import com.goalguard.backend.dto.request.auth.ResetPasswordRequest;
import com.goalguard.backend.dto.request.auth.SendNotificationRequest;
import com.goalguard.backend.dto.response.auth.AccountResponse;

public interface AuthService {
    AccountResponse register(RegisterRequest request);

    AccountResponse login(LoginRequest request);

    AccountResponse forgotPassword(ForgotPasswordRequest request);

    AccountResponse resetPassword(ResetPasswordRequest request);

    AccountResponse notify(SendNotificationRequest request);
}
