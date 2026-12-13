package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

public final class BookingRequest extends BookingRequestFields {
    @JsonProperty("user_id")
    void userId(Object value) {
        set("user_id", value);
    }

    @JsonProperty("court_id")
    void courtId(Object value) {
        set("court_id", value);
    }

    @JsonProperty("booking_date")
    void bookingDate(String value) {
        set("booking_date", value);
    }

    @JsonProperty("start_time")
    void startTime(String value) {
        set("start_time", value);
    }

    @JsonProperty("end_time")
    void endTime(String value) {
        set("end_time", value);
    }

    @JsonProperty("payment_method")
    void paymentMethod(String value) {
        set("payment_method", value);
    }

    @AssertTrue(message = "user_id phải là số nguyên dương")
    public boolean isUserIdValid() {
        return positiveId("user_id");
    }

    @AssertTrue(message = "court_id phải là số nguyên dương")
    public boolean isCourtIdValid() {
        return positiveId("court_id");
    }

    @AssertTrue(message = "booking_date phải là ngày hợp lệ theo định dạng yyyy-MM-dd")
    public boolean isBookingDateValid() {
        try {
            return hasText("booking_date") && bookingDateValue() != null;
        } catch (DateTimeParseException exception) {
            return false;
        }
    }

    @AssertTrue(message = "Giờ đặt phải hợp lệ và giờ kết thúc phải sau giờ bắt đầu")
    public boolean isTimeRangeValid() {
        try {
            return hasText("start_time") && hasText("end_time") && endTimeValue().isAfter(startTimeValue());
        } catch (DateTimeParseException exception) {
            return false;
        }
    }

    public LocalDate bookingDateValue() {
        return LocalDate.parse((String) get("booking_date"));
    }

    public LocalTime startTimeValue() {
        return LocalTime.parse((String) get("start_time"));
    }

    public LocalTime endTimeValue() {
        return LocalTime.parse((String) get("end_time"));
    }

    @NotBlank(message = "Phương thức thanh toán không được để trống")
    @Size(max = 255, message = "Phương thức thanh toán không được vượt quá 255 ký tự")
    public String getPaymentMethod() {
        return textValue("payment_method");
    }
}
