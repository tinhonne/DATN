package com.goalguard.backend.dto.request.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateResidenceRuleRequest(
    @NotBlank(message = "Tiêu đề nội quy không được để trống")
    @Size(max = 255, message = "Tiêu đề nội quy không được vượt quá 255 ký tự")
    String title,

    String content
) {}
