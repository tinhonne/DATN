package com.goalguard.backend.exception.error;

import com.goalguard.backend.exception.ErrorDefinition;
import org.springframework.http.HttpStatus;

public enum PaymentError implements ErrorDefinition {
    INVALID_PAYMENT("Dữ liệu thanh toán không hợp lệ", HttpStatus.BAD_REQUEST),
    PAYMENT_UNAVAILABLE("Không thể kết nối dịch vụ thanh toán", HttpStatus.BAD_GATEWAY);

    private final String message;
    private final HttpStatus httpStatus;

    PaymentError(String message, HttpStatus httpStatus) {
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
