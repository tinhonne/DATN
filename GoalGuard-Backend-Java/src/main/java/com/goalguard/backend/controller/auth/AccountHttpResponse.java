package com.goalguard.backend.controller.auth;

import com.goalguard.backend.base.response.BaseResponse;

import com.goalguard.backend.dto.response.auth.AccountResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

final class AccountHttpResponse {
    private AccountHttpResponse() {
    }

    static ResponseEntity<BaseResponse<Object>> toHttp(AccountResponse result) {
        var response = ResponseEntity.status(result.status());
        if (result.authorization() != null) {
            response.header(HttpHeaders.AUTHORIZATION, result.authorization());
        }
        return response.body(BaseResponse.success(result.body()));
    }
}
