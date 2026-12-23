package com.goalguard.backend.exception.error;

import com.goalguard.backend.exception.ErrorDefinition;
import org.springframework.http.HttpStatus;

public enum UserError implements ErrorDefinition {
    USER_NOT_FOUND("Không tìm thấy người dùng", HttpStatus.NOT_FOUND),
    EMPLOYEE_NOT_FOUND("Không tìm thấy nhân viên", HttpStatus.NOT_FOUND),
    EMAIL_EXISTED("Email đã tồn tại", HttpStatus.CONFLICT),
    PHONE_EXISTED("Số điện thoại đã tồn tại", HttpStatus.CONFLICT),
    INVALID_ROLE("Vai trò không hợp lệ", HttpStatus.BAD_REQUEST),
    INCORRECT_OLD_PASSWORD("Mật khẩu hiện tại không đúng", HttpStatus.UNAUTHORIZED);

    private final String message;
    private final HttpStatus httpStatus;

    UserError(String message, HttpStatus httpStatus) {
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
