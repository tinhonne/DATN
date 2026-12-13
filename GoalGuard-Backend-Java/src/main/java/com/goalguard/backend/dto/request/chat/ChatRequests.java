package com.goalguard.backend.dto.request.chat;

public final class ChatRequests {
    private ChatRequests() {}

    public record SendRequest(String message, String sessionId, Long userId) {}
    public record ClearHistoryRequest(String sessionId) {}
}
