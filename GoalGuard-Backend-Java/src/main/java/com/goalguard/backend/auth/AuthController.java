package com.goalguard.backend.auth;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.goalguard.backend.auth.AccountDtos.*;

@RestController
@RequestMapping("/api/auth")
class AuthController {
    private final AuthService service;

    AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/register")
    ResponseEntity<?> register(@RequestBody Register request) {
        return service.register(request).toHttp();
    }

    @PostMapping("/login")
    ResponseEntity<?> login(@RequestBody Login request) {
        return service.login(request).toHttp();
    }

    @PostMapping("/forgot-password")
    ResponseEntity<?> forgotPassword(@RequestBody Email request) {
        return service.forgotPassword(request).toHttp();
    }

    @PostMapping("/reset-password")
    ResponseEntity<?> resetPassword(@RequestBody Reset request) {
        return service.resetPassword(request).toHttp();
    }

    @PostMapping("/notifications")
    ResponseEntity<?> notify(@RequestBody Notification request) {
        return service.notify(request).toHttp();
    }
}
