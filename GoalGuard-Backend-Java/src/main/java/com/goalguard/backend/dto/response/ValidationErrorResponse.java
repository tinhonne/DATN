package com.goalguard.backend.dto.response;

import java.util.List;
import java.util.Map;

public record ValidationErrorResponse(List<ValidationError> errors) {
    public record ValidationError(String field, String reason, String message, Map<String, Object> params) {}
}
