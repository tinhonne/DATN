package com.goalguard.backend.dto.response.auth;

import com.fasterxml.jackson.databind.node.TextNode;

public record AccountResponse(int status, Object body, String authorization) {
    public static AccountResponse withBody(int status, Object body) {
        return new AccountResponse(status, body, null);
    }

    public static AccountResponse message(int status, String message) {
        return withBody(status, new AccountMessageResponse(message));
    }

    public static AccountResponse text(int status, String text) {
        return withBody(status, TextNode.valueOf(text));
    }
}
