package com.goalguard.backend.dto.request.content;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.goalguard.backend.util.content.ContentRequestValues;
import java.util.List;

public record TournamentRequest(ObjectNode fields) {
    private static final List<String> FIELDS = List.of("name", "info", "teams", "matches",
        "group_count", "prizes", "status", "approval_status", "id_users", "image");

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public TournamentRequest {}

    public JsonNode value(String field) {
        return fields.get(field);
    }

    public boolean hasUpdates() {
        return FIELDS.stream().anyMatch(field -> ContentRequestValues.hasValue(value(field)));
    }

    public void echoFields(ObjectNode response) {
        for (String field : FIELDS) {
            if (fields.has(field)) {
                response.set(field, value(field));
            }
        }
    }
}
