package com.goalguard.backend.dto.request.content;

import com.fasterxml.jackson.annotation.JsonProperty;

public record TournamentApprovalRequest(@JsonProperty("approval_status") String approvalStatus) {}
