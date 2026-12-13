package com.goalguard.backend.dto.request.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class ChatRequests {
    private ChatRequests() {}

    public record SendRequest(
        @NotBlank @Size(max = 2000) String message,
        @NotBlank @Pattern(regexp = "[a-zA-Z0-9_-]{10,128}") String sessionId,
        Long userId
    ) {}
    public record ClearHistoryRequest(@NotBlank @Pattern(regexp = "[a-zA-Z0-9_-]{10,128}") String sessionId) {}
}
