package com.goalguard.backend.controller.auth;

import com.goalguard.backend.auth.LegacyToken;
import com.goalguard.backend.dto.request.CreateRequest;
import com.goalguard.backend.dto.request.auth.ChangePasswordRequest;
import com.goalguard.backend.dto.request.auth.ProfileUpdateRequest;
import com.goalguard.backend.dto.request.auth.UserWriteRequest;
import com.goalguard.backend.dto.response.auth.AccountDataResponse;
import com.goalguard.backend.dto.response.auth.UserResponse;
import com.goalguard.backend.service.auth.UserService;
import jakarta.validation.Valid;
import jakarta.validation.groups.Default;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
public class UserController {
    private final UserService service;

    UserController(UserService service) {
        this.service = service;
    }

    @PostMapping("/search")
    ResponseEntity<?> listUsers(@RequestParam(defaultValue = "1") long page,
                                @RequestParam(defaultValue = "10000") int limit) {
        return AccountHttpResponse.toHttp(service.listUsers(page, limit));
    }

    @GetMapping("/searchByEmail")
    AccountDataResponse<List<UserResponse>> searchByEmail(@RequestParam(defaultValue = "undefined") String email) {
        return service.searchByEmail(email);
    }

    @GetMapping("/profile")
    ResponseEntity<?> profile(@RequestAttribute(LegacyToken.ATTRIBUTE) LegacyToken.Claims claims) {
        return AccountHttpResponse.toHttp(service.profile(claims));
    }

    @GetMapping("/profile/{id}")
    ResponseEntity<?> profileById(@PathVariable long id) {
        return AccountHttpResponse.toHttp(service.profileById(id));
    }

    @PostMapping
    ResponseEntity<?> create(@Validated({Default.class, CreateRequest.class}) @RequestBody UserWriteRequest request) {
        return AccountHttpResponse.toHttp(service.create(request));
    }

    @PutMapping("/{id}")
    ResponseEntity<?> update(@PathVariable long id, @Valid @RequestBody UserWriteRequest request) {
        return AccountHttpResponse.toHttp(service.update(id, request));
    }

    @PutMapping("/updateProfile/{id}")
    ResponseEntity<?> updateProfile(@PathVariable long id, @Valid @RequestBody ProfileUpdateRequest request) {
        return AccountHttpResponse.toHttp(service.updateProfile(id, request));
    }

    @PutMapping("/changePassword/{id}")
    ResponseEntity<?> changePassword(@PathVariable long id, @Valid @RequestBody ChangePasswordRequest request) {
        return AccountHttpResponse.toHttp(service.changePassword(id, request));
    }

    @DeleteMapping("/{id}")
    ResponseEntity<?> delete(@PathVariable long id) {
        return AccountHttpResponse.toHttp(service.delete(id));
    }
}
