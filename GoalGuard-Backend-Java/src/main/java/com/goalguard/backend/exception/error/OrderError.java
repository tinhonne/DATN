package com.goalguard.backend.exception.error;

import com.goalguard.backend.exception.ErrorDefinition;
import org.springframework.http.HttpStatus;

public enum OrderError implements ErrorDefinition {
    ORDER_NOT_FOUND("Không tìm thấy đơn hàng", HttpStatus.NOT_FOUND),
    INVALID_ORDER_STATUS("Trạng thái đơn hàng không hợp lệ", HttpStatus.BAD_REQUEST),
    PRICE_CHANGED("Giá sản phẩm đã thay đổi", HttpStatus.BAD_REQUEST);

    private final String message;
    private final HttpStatus httpStatus;

    OrderError(String message, HttpStatus httpStatus) {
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
