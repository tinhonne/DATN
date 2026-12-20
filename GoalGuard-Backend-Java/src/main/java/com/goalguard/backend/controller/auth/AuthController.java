package com.goalguard.backend.controller.auth;

import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.dto.request.auth.ForgotPasswordRequest;
import com.goalguard.backend.dto.request.auth.LoginRequest;
import com.goalguard.backend.dto.request.auth.RegisterRequest;
import com.goalguard.backend.dto.request.auth.ResetPasswordRequest;
import com.goalguard.backend.dto.request.auth.SendNotificationRequest;
import com.goalguard.backend.service.auth.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {
    private final AuthService service;

    AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping(ApiRoutes.AUTH_REGISTER)
    ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        return AccountHttpResponse.toHttp(service.register(request));
    }

    @PostMapping(ApiRoutes.AUTH_LOGIN)
    ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        return AccountHttpResponse.toHttp(service.login(request));
    }

    @PostMapping(ApiRoutes.AUTH_FORGOT_PASSWORD)
    ResponseEntity<?> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        return AccountHttpResponse.toHttp(service.forgotPassword(request));
    }

    @PostMapping(ApiRoutes.AUTH_RESET_PASSWORD)
    ResponseEntity<?> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        return AccountHttpResponse.toHttp(service.resetPassword(request));
    }

    @PostMapping(ApiRoutes.AUTH_NOTIFY)
    ResponseEntity<?> notify(@Valid @RequestBody SendNotificationRequest request) {
        return AccountHttpResponse.toHttp(service.notify(request));
    }
}
