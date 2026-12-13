package com.goalguard.backend.dto.response.content;

import com.fasterxml.jackson.annotation.JsonProperty;

public record TournamentResponse(Integer id, String name, String info, Integer teams, Integer matches,
                                 @JsonProperty("group_count") Integer groupCount, Integer prizes, String status,
                                 @JsonProperty("approval_status") String approvalStatus,
                                 @JsonProperty("id_users") Integer userId, String image) {}
