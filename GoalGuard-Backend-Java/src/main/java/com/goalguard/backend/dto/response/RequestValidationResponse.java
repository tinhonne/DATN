package com.goalguard.backend.dto.response;

import java.util.Map;

public record RequestValidationResponse(boolean success, String message, Map<String, String> errors) {}
