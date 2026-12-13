package com.goalguard.backend.dto.request.content;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.goalguard.backend.dto.request.CreateRequest;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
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

    @AssertTrue(message = "tournament_id là bắt buộc", groups = CreateRequest.class)
    public boolean isCreateTournamentIdValid() {
        return fields.hasNonNull("tournament_id");
    }

    @AssertTrue(message = "tournament_id phải là số nguyên dương")
    public boolean isTournamentIdValid() {
        return !fields.has("tournament_id") || ContentRequestChecks.integerAtLeast(value("tournament_id"), 1);
    }

    @AssertTrue(message = "result_info và image phải là giá trị đơn")
    public boolean isTextFieldsValid() {
        return List.of("result_info", "image").stream()
            .allMatch(field -> !fields.has(field) || value(field).isValueNode());
    }

    @Size(max = 500, message = "Đường dẫn ảnh kết quả giải đấu không được vượt quá 500 ký tự")
    public String getImage() {
        var field = value("image");
        return field != null && field.isValueNode() && !field.isNull() ? field.asText() : null;
    }
}
