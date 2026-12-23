package com.goalguard.backend.exception.error;

import com.goalguard.backend.exception.ErrorDefinition;
import org.springframework.http.HttpStatus;

public enum CommonError implements ErrorDefinition {
    INVALID_INPUT("Dữ liệu không hợp lệ", HttpStatus.BAD_REQUEST),
    INVALID_PAGE_REQUEST("Thông tin phân trang không hợp lệ", HttpStatus.BAD_REQUEST),
    FORBIDDEN("Không có quyền truy cập", HttpStatus.FORBIDDEN),
    RESOURCE_NOT_FOUND("Không tìm thấy tài nguyên", HttpStatus.NOT_FOUND),
    CONCURRENT_MODIFICATION("Dữ liệu đã được thay đổi bởi yêu cầu khác", HttpStatus.CONFLICT),
    DATA_CONFLICT("Dữ liệu trùng lặp hoặc đang được sử dụng", HttpStatus.CONFLICT),
    INTERNAL_SERVER_ERROR("Lỗi hệ thống, vui lòng thử lại sau", HttpStatus.INTERNAL_SERVER_ERROR);

    private final String message;
    private final HttpStatus httpStatus;

    CommonError(String message, HttpStatus httpStatus) {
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
