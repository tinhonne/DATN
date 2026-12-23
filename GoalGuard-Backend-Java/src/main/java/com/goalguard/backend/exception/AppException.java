package com.goalguard.backend.exception;

public class AppException extends RuntimeException {
    private final ErrorDefinition errorCode;
    private final Object result;

    public AppException(ErrorDefinition errorCode) {
        this(errorCode, null);
    }

    public AppException(ErrorDefinition errorCode, Object result) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
        this.result = result;
    }

    public ErrorDefinition getErrorCode() {
        return errorCode;
    }

    public Object getResult() {
        return result;
    }
}
