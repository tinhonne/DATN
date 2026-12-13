package com.goalguard.backend.dto.request.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateBookingStatusRequest(
    @NotBlank(message = "Trạng thái đặt sân không được để trống")
    @Size(max = 255, message = "Trạng thái đặt sân không được vượt quá 255 ký tự")
    String status
) {}
