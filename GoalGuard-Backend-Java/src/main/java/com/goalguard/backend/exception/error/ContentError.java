package com.goalguard.backend.exception.error;

import com.goalguard.backend.exception.ErrorDefinition;
import org.springframework.http.HttpStatus;

public enum ContentError implements ErrorDefinition {
    NEWS_NOT_FOUND("Không tìm thấy tin tức", HttpStatus.NOT_FOUND),
    TOURNAMENT_NOT_FOUND("Không tìm thấy giải đấu", HttpStatus.NOT_FOUND),
    RESULT_NOT_FOUND("Không tìm thấy kết quả giải đấu", HttpStatus.NOT_FOUND);

    private final String message;
    private final HttpStatus httpStatus;

    ContentError(String message, HttpStatus httpStatus) {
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
