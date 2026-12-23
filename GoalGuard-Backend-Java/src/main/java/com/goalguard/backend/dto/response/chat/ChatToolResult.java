package com.goalguard.backend.dto.response.chat;

import java.util.List;

public record ChatToolResult<T>(String status, String message, List<T> items) {
    public static <T> ChatToolResult<T> ok(List<T> items) {
        return new ChatToolResult<>(items.isEmpty() ? "NO_RESULTS" : "OK", null, items);
    }
    public static <T> ChatToolResult<T> error(String status, String message) {
        return new ChatToolResult<>(status, message, List.of());
    }
}
