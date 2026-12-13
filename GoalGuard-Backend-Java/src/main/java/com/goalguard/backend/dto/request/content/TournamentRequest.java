package com.goalguard.backend.dto.request.content;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.goalguard.backend.dto.request.CreateRequest;
import com.goalguard.backend.util.content.ContentRequestValues;
import jakarta.validation.constraints.AssertTrue;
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

    @AssertTrue(message = "name là bắt buộc", groups = CreateRequest.class)
    public boolean isCreateNameValid() {
        return ContentRequestChecks.nonBlankText(value("name"));
    }

    @AssertTrue(message = "teams, matches, group_count, prizes phải là số nguyên không âm và id_users phải dương")
    public boolean isNumericFieldsValid() {
        return List.of("teams", "matches", "group_count", "prizes").stream()
            .allMatch(field -> !fields.hasNonNull(field) || ContentRequestChecks.integerAtLeast(value(field), 0))
            && (!fields.hasNonNull("id_users") || ContentRequestChecks.integerAtLeast(value("id_users"), 1));
    }

    @AssertTrue(message = "name phải là chuỗi có nội dung khi được gửi")
    public boolean isNameValid() {
        return !fields.hasNonNull("name") || ContentRequestChecks.nonBlankText(value("name"));
    }

    @AssertTrue(message = "info, status, approval_status và image phải là giá trị đơn")
    public boolean isTextFieldsValid() {
        return List.of("info", "status", "approval_status", "image").stream()
            .allMatch(field -> !fields.has(field) || value(field).isValueNode());
    }
}
