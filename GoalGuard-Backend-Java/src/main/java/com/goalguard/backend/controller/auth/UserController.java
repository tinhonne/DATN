package com.goalguard.backend.controller.auth;

import com.goalguard.backend.base.response.BaseResponse;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import com.goalguard.backend.auth.AccountPrincipal;
import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.auth.LegacyToken;
import com.goalguard.backend.dto.request.auth.ChangePasswordRequest;
import com.goalguard.backend.dto.request.auth.CreateUserRequest;
import com.goalguard.backend.dto.request.auth.ProfileUpdateRequest;
import com.goalguard.backend.dto.request.auth.UpdateUserRequest;
import com.goalguard.backend.dto.response.auth.AccountDataResponse;
import com.goalguard.backend.dto.response.auth.UserResponse;
import com.goalguard.backend.service.auth.UserService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class UserController {
    private final UserService service;

    @PostMapping(ApiRoutes.USER_LIST_USERS)
    ResponseEntity<BaseResponse<Object>> listUsers(@RequestParam(defaultValue = "1") long page,
                                @RequestParam(defaultValue = "10000") int limit) {
        return AccountHttpResponse.toHttp(service.listUsers(page, limit));
    }

    @GetMapping(ApiRoutes.USER_SEARCH_BY_EMAIL)
    BaseResponse<AccountDataResponse<List<UserResponse>>> searchByEmail(@RequestParam(defaultValue = "undefined") String email) {
        return BaseResponse.success(service.searchByEmail(email));
    }

    @GetMapping(ApiRoutes.USER_PROFILE)
    ResponseEntity<BaseResponse<Object>> profile(@RequestAttribute(LegacyToken.ATTRIBUTE) LegacyToken.Claims claims) {
        return AccountHttpResponse.toHttp(service.profile(claims));
    }

    @GetMapping(ApiRoutes.USER_PROFILE_BY_ID)
    ResponseEntity<BaseResponse<Object>> profileById(@PathVariable long id) {
        return AccountHttpResponse.toHttp(service.profileById(id));
    }

    @PostMapping(ApiRoutes.USER_CREATE)
    ResponseEntity<BaseResponse<Object>> create(@Valid @RequestBody CreateUserRequest request) {
        return AccountHttpResponse.toHttp(service.create(request));
    }

    @PutMapping(ApiRoutes.USER_UPDATE)
    ResponseEntity<BaseResponse<Object>> update(@PathVariable long id, @Valid @RequestBody UpdateUserRequest request) {
        return AccountHttpResponse.toHttp(service.update(id, request));
    }

    @PutMapping(ApiRoutes.USER_UPDATE_PROFILE)
    ResponseEntity<BaseResponse<Object>> updateProfile(@PathVariable long id, @Valid @RequestBody ProfileUpdateRequest request,
                                    @RequestAttribute(AccountPrincipal.ATTRIBUTE) AccountPrincipal actor) {
        return AccountHttpResponse.toHttp(service.updateProfile(id, request, actor));
    }

    @PutMapping(ApiRoutes.USER_CHANGE_PASSWORD)
    ResponseEntity<BaseResponse<Object>> changePassword(@PathVariable long id, @Valid @RequestBody ChangePasswordRequest request) {
        return AccountHttpResponse.toHttp(service.changePassword(id, request));
    }

    @DeleteMapping(ApiRoutes.USER_DELETE)
    ResponseEntity<BaseResponse<Object>> delete(@PathVariable long id) {
        return AccountHttpResponse.toHttp(service.delete(id));
    }
}
