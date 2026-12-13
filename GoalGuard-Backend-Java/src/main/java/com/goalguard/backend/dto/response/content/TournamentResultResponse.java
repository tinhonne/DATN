package com.goalguard.backend.dto.response.content;

import com.fasterxml.jackson.annotation.JsonProperty;

public record TournamentResultResponse(Integer id, @JsonProperty("tournament_id") Integer tournamentId,
                                       @JsonProperty("result_info") String resultInfo, String image) {}
