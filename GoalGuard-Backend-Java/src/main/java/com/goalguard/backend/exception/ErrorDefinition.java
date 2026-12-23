package com.goalguard.backend.exception;

import org.springframework.http.HttpStatus;

public interface ErrorDefinition {
    String getMessage();
    HttpStatus getHttpStatus();

    default String getCode() {
        return ((Enum<?>) this).name();
    }
}
