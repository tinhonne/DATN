package com.goalguard.backend.dto.response.content;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

public record NamedTournamentResultResponse(@JsonUnwrapped TournamentResultResponse result,
                                            @JsonProperty("tournament_name") String tournamentName) {}
