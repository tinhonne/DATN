package com.goalguard.backend.dto.request.content;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

public record TournamentApprovalRequest(@JsonProperty("approval_status") @NotBlank String approvalStatus) {}
