package com.goalguard.backend.dto.request.content;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateTournamentRequest(ObjectNode fields) {
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public CreateTournamentRequest {}

    public JsonNode value(String field) {
        return fields.get(field);
    }

    @AssertTrue(message = "name là bắt buộc")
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

    @Size(max = 255, message = "Tên giải đấu không được vượt quá 255 ký tự")
    public String getName() {
        var field = value("name");
        return field != null && field.isValueNode() && !field.isNull() ? field.asText() : null;
    }

    @Size(max = 255, message = "Trạng thái giải đấu không được vượt quá 255 ký tự")
    public String getStatus() {
        var field = value("status");
        return field != null && field.isValueNode() && !field.isNull() ? field.asText() : null;
    }

    @Size(max = 255, message = "Trạng thái duyệt giải đấu không được vượt quá 255 ký tự")
    public String getApprovalStatus() {
        var field = value("approval_status");
        return field != null && field.isValueNode() && !field.isNull() ? field.asText() : null;
    }

    @Size(max = 500, message = "Đường dẫn ảnh giải đấu không được vượt quá 500 ký tự")
    public String getImage() {
        var field = value("image");
        return field != null && field.isValueNode() && !field.isNull() ? field.asText() : null;
    }
}
