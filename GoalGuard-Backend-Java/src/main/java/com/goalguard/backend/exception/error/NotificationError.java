package com.goalguard.backend.exception.error;

import com.goalguard.backend.exception.ErrorDefinition;
import org.springframework.http.HttpStatus;

public enum NotificationError implements ErrorDefinition {
    NO_ACTIVE_RECIPIENTS("Không tìm thấy tài khoản đang hoạt động trong nhóm đã chọn", HttpStatus.BAD_REQUEST),
    INVALID_RECIPIENTS("Hãy chọn lại người nhận. Tài khoản không hoạt động hoặc ngoài phạm vi gửi", HttpStatus.BAD_REQUEST),
    NOTIFICATION_NOT_FOUND("Không tìm thấy thông báo", HttpStatus.NOT_FOUND),
    INVALID_NOTIFICATION_ROLE("Vai trò nhận thông báo không hợp lệ", HttpStatus.BAD_REQUEST),
    INVALID_CUSTOM_TYPE("Vui lòng nhập tên loại thông báo tùy chỉnh và chỉ sử dụng tên này với loại tùy chỉnh", HttpStatus.BAD_REQUEST),
    INVALID_DATE_RANGE("Ngày gửi từ ngày phải nhỏ hơn hoặc bằng đến ngày", HttpStatus.BAD_REQUEST);

    private final String message;
    private final HttpStatus status;

    NotificationError(String message, HttpStatus status) {
        this.message = message;
        this.status = status;
    }

    @Override public String getMessage() { return message; }
    @Override public HttpStatus getHttpStatus() { return status; }
}
