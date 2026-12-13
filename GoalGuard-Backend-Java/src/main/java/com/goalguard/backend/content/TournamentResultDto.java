package com.goalguard.backend.content;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.fasterxml.jackson.annotation.JsonValue;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;

final class TournamentResultDto {
    private TournamentResultDto() {}

    private static final List<String> FIELDS = List.of("tournament_id", "result_info", "image");

    record Request(ObjectNode fields) {
        @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
        Request {}

        JsonNode value(String field) {
            return fields.get(field);
        }

        boolean hasUpdates() {
            return FIELDS.stream().anyMatch(fields::has);
        }

        Changed response(JsonNode id) {
            ObjectNode json = JsonNodeFactory.instance.objectNode();
            json.set("id", id);
            for (String field : FIELDS) {
                if (fields.has(field)) {
                    json.set(field, value(field));
                }
            }
            return new Changed(json);
        }
    }

    record Changed(ObjectNode json) {
        @JsonValue
        public ObjectNode asJson() {
            return json;
        }
    }

    record Response(Integer id, @JsonProperty("tournament_id") Integer tournamentId,
                    @JsonProperty("result_info") String resultInfo, String image) {
        static Response from(TournamentResultEntity result) {
            return new Response(result.id, result.tournamentId, result.resultInfo, result.image);
        }
    }

    record NamedResponse(@JsonUnwrapped Response result, @JsonProperty("tournament_name") String tournamentName) {
        static NamedResponse from(TournamentResultRepository.NamedResult result) {
            return new NamedResponse(new Response(result.getId(), result.getTournamentId(), result.getResultInfo(),
                result.getImage()), result.getTournamentName());
        }
    }
}
