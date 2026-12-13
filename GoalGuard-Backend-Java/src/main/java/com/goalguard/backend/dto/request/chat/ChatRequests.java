package com.goalguard.backend.dto.request.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class ChatRequests {
    private ChatRequests() {}

    public record SendRequest(
        @NotBlank(message = "Tin nhắn không được để trống")
        @Size(max = 2000, message = "Tin nhắn không được vượt quá 2000 ký tự") String message,
        @NotBlank(message = "Mã phiên không được để trống")
        @Pattern(regexp = "[a-zA-Z0-9_-]{10,128}", message = "Mã phiên không hợp lệ") String sessionId,
        Long userId
    ) {}
    public record ClearHistoryRequest(
        @NotBlank(message = "Mã phiên không được để trống")
        @Pattern(regexp = "[a-zA-Z0-9_-]{10,128}", message = "Mã phiên không hợp lệ") String sessionId) {}
}
