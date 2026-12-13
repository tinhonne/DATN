package com.goalguard.backend.dto.request.content;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;

public record TournamentResultRequest(ObjectNode fields) {
    private static final List<String> FIELDS = List.of("tournament_id", "result_info", "image");

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public TournamentResultRequest {}

    public JsonNode value(String field) {
        return fields.get(field);
    }

    public boolean hasUpdates() {
        return FIELDS.stream().anyMatch(fields::has);
    }

    public void echoFields(ObjectNode response) {
        for (String field : FIELDS) {
            if (fields.has(field)) {
                response.set(field, value(field));
            }
        }
    }
}
