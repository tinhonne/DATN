package com.goalguard.backend.exception.error;

import com.goalguard.backend.exception.ErrorDefinition;
import org.springframework.http.HttpStatus;

public enum ChatError implements ErrorDefinition {
    CHAT_UNAVAILABLE("Chatbot tạm thời không khả dụng", HttpStatus.SERVICE_UNAVAILABLE),
    INVALID_SESSION("Phiên trò chuyện không hợp lệ", HttpStatus.BAD_REQUEST),
    RATE_LIMITED("Bạn đã gửi quá nhiều tin nhắn. Vui lòng thử lại sau.", HttpStatus.TOO_MANY_REQUESTS);

    private final String message;
    private final HttpStatus httpStatus;

    ChatError(String message, HttpStatus httpStatus) {
        this.message = message;
        this.httpStatus = httpStatus;
    }

    @Override
    public String getMessage() {
        return message;
    }

    @Override
    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
