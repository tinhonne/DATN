package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateBookingRequest(
    @JsonProperty("user_id")
    @Positive(message = "Mã người dùng phải lớn hơn 0")
    @NotNull(message = "Mã người dùng không được để trống")
    Integer userId,

    @JsonProperty("court_id")
    @Positive(message = "Mã sân phải lớn hơn 0")
    @NotNull(message = "Mã sân không được để trống")
    Integer courtId,

    @JsonProperty("booking_date")
    @NotBlank(message = "Ngày đặt sân không được để trống")
    String bookingDate,

    @JsonProperty("start_time")
    @NotBlank(message = "Giờ bắt đầu không được để trống")
    String startTime,

    @JsonProperty("end_time")
    @NotBlank(message = "Giờ kết thúc không được để trống")
    String endTime,

    @JsonProperty("payment_method")
    @NotBlank(message = "Phương thức thanh toán không được để trống")
    @Size(max = 255, message = "Phương thức thanh toán không được vượt quá 255 ký tự")
    String paymentMethod
) {}
