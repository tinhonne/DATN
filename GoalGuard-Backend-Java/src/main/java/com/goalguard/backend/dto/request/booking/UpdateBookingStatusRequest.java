package com.goalguard.backend.dto.request.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateBookingStatusRequest(
    @NotBlank(message = "Trạng thái đặt sân không được để trống")
    @Pattern(regexp = "pending|approved|final|rejected", message = "Trạng thái đặt sân không hợp lệ")
    String status
) {}
