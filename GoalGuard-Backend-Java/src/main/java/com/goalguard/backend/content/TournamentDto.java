package com.goalguard.backend.content;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.fasterxml.jackson.annotation.JsonValue;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;

final class TournamentDto {
    private TournamentDto() {}

    // Legacy form responses echo present JSON fields, including fields omitted from the SQL update.
    private static final List<String> FIELDS = List.of("name", "info", "teams", "matches",
        "group_count", "prizes", "status", "approval_status", "id_users", "image");

    record Request(ObjectNode fields) {
        @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
        Request {}

        JsonNode value(String field) {
            return fields.get(field);
        }

        boolean hasUpdates() {
            return FIELDS.stream().anyMatch(field -> ContentRequestValues.hasValue(value(field)));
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

    record Approval(@JsonProperty("approval_status") String approvalStatus) {}

    record Response(Integer id, String name, String info, Integer teams, Integer matches,
                    @JsonProperty("group_count") Integer groupCount, Integer prizes, String status,
                    @JsonProperty("approval_status") String approvalStatus,
                    @JsonProperty("id_users") Integer userId, String image) {
        static Response from(TournamentEntity tournament) {
            return new Response(tournament.id, tournament.name, tournament.info, tournament.teams,
                tournament.matches, tournament.groupCount, tournament.prizes, tournament.status,
                tournament.approvalStatus, tournament.userId, tournament.image);
        }
    }

    record UserResponse(@JsonUnwrapped Response tournament, @JsonProperty("user_name") String userName) {
        static UserResponse from(TournamentRepository.UserTournamentRow tournament) {
            return new UserResponse(new Response(tournament.getId(), tournament.getName(), tournament.getInfo(),
                tournament.getTeams(), tournament.getMatches(), tournament.getGroupCount(), tournament.getPrizes(),
                tournament.getStatus(), tournament.getApprovalStatus(), tournament.getUserId(), tournament.getImage()),
                tournament.getUserName());
        }
    }
}
