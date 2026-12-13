package com.goalguard.backend.dto.request.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateOrderStatusRequest(@NotBlank @Pattern(regexp = "pending|approved|final|rejected") String status) {}
