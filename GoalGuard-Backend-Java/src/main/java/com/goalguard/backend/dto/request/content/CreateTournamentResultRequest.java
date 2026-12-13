package com.goalguard.backend.dto.request.content;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateTournamentResultRequest(ObjectNode fields) {
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public CreateTournamentResultRequest {}

    public JsonNode value(String field) {
        return fields.get(field);
    }

    @AssertTrue(message = "tournament_id là bắt buộc")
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
