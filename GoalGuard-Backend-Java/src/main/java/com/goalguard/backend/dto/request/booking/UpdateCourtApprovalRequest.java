package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateCourtApprovalRequest(
    @JsonProperty("approval_status")
    @NotBlank(message = "Trạng thái duyệt không được để trống")
    @Size(max = 255, message = "Trạng thái duyệt không được vượt quá 255 ký tự")
    String approvalStatus
) {}
