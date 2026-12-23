package com.goalguard.backend.exception.error;

import com.goalguard.backend.exception.ErrorDefinition;
import org.springframework.http.HttpStatus;

public enum BookingError implements ErrorDefinition {
    INVALID_BOOKING_TIME("Ngày hoặc giờ đặt sân không đúng định dạng", HttpStatus.BAD_REQUEST),
    INVALID_TIME_RANGE("Giờ kết thúc phải sau giờ bắt đầu", HttpStatus.BAD_REQUEST),
    COURT_UNAVAILABLE("Sân hiện không thể đặt lịch", HttpStatus.CONFLICT),
    BOOKING_TIME_CONFLICT("Khung giờ này đã có người đặt", HttpStatus.CONFLICT),
    CUSTOMER_CANNOT_CANCEL("Chỉ có thể hủy lịch của bạn chưa thanh toán và chưa đến giờ chơi", HttpStatus.CONFLICT),
    BOOKING_CANCELLED("Lịch đã bị hủy do sân ngừng hoạt động hoặc không còn tồn tại", HttpStatus.CONFLICT),
    COURT_NOT_FOUND("Không tìm thấy sân", HttpStatus.NOT_FOUND),
    COURT_EXISTED("Tên sân đã tồn tại", HttpStatus.CONFLICT),
    COURT_HAS_BOOKINGS("Sân còn lịch chưa kết thúc. Vui lòng xác nhận hủy lịch và thông báo cho người đặt.", HttpStatus.CONFLICT),
    REVIEW_NOT_FOUND("Không tìm thấy đánh giá", HttpStatus.NOT_FOUND),
    CATALOG_EXISTED("Tên danh mục đã tồn tại", HttpStatus.CONFLICT),
    CATALOG_IN_USE("Danh mục đang được sử dụng", HttpStatus.CONFLICT),
    CATALOG_NOT_FOUND("Không tìm thấy danh mục", HttpStatus.NOT_FOUND),
    PRODUCT_EXISTED("Tên dịch vụ đã tồn tại", HttpStatus.CONFLICT),
    PRODUCT_NOT_FOUND("Không tìm thấy dịch vụ", HttpStatus.NOT_FOUND);

    private final String message;
    private final HttpStatus httpStatus;

    BookingError(String message, HttpStatus httpStatus) {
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
