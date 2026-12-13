package com.goalguard.backend.dto.response.content;

import com.fasterxml.jackson.annotation.JsonValue;
import com.fasterxml.jackson.databind.node.ObjectNode;

public record TournamentResultChangedResponse(ObjectNode json) {
    @JsonValue
    public ObjectNode asJson() {
        return json;
    }
}
