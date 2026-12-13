package com.goalguard.backend.dto.response.content;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

public record UserTournamentResponse(@JsonUnwrapped TournamentResponse tournament,
                                     @JsonProperty("user_name") String userName) {}
