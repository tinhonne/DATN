package com.goalguard.backend.auth;

import com.fasterxml.jackson.databind.node.TextNode;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

record AccountResponse(int status, Object body, String authorization) {
    static AccountResponse withBody(int status, Object body) {
        return new AccountResponse(status, body, null);
    }

    static AccountResponse message(int status, String message) {
        return withBody(status, new AccountDtos.Message(message));
    }

    static AccountResponse text(int status, String text) {
        return withBody(status, TextNode.valueOf(text));
    }

    ResponseEntity<?> toHttp() {
        var response = ResponseEntity.status(status);
        if (authorization != null) {
            response.header(HttpHeaders.AUTHORIZATION, authorization);
        }
        return response.body(body);
    }
}
