package com.goalguard.backend.exception.error;

import com.goalguard.backend.exception.ErrorDefinition;
import org.springframework.http.HttpStatus;

public enum UploadError implements ErrorDefinition {
    UPLOAD_FILE_REQUIRED("Vui lòng chọn ảnh cần tải lên", HttpStatus.BAD_REQUEST),
    UPLOAD_INVALID_IMAGE("Ảnh không hợp lệ. Chỉ hỗ trợ JPG, JPEG, PNG, GIF, WebP đúng định dạng", HttpStatus.BAD_REQUEST),
    UPLOAD_FILE_TOO_LARGE("Dung lượng ảnh vượt quá giới hạn cho phép", HttpStatus.PAYLOAD_TOO_LARGE),
    UPLOAD_TIMEOUT("Tải ảnh quá thời gian cho phép. Vui lòng thử lại", HttpStatus.GATEWAY_TIMEOUT),
    UPLOAD_STORAGE_UNAVAILABLE("Không thể lưu ảnh. Vui lòng thử lại sau", HttpStatus.BAD_GATEWAY);

    private final String message;
    private final HttpStatus httpStatus;

    UploadError(String message, HttpStatus httpStatus) {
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
