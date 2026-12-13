package com.goalguard.backend.dto.request.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateOrderStatusRequest(
    @NotBlank(message = "Trạng thái không được để trống")
    @Pattern(regexp = "pending|approved|final|rejected", message = "Trạng thái không hợp lệ")
    String status
) {}
