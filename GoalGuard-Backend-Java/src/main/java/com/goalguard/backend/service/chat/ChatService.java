package com.goalguard.backend.service.chat;

import com.goalguard.backend.dto.response.chat.ChatResponses.ChatReply;
import com.goalguard.backend.dto.response.chat.ChatResponses.ChatTurn;
import com.goalguard.backend.dto.response.chat.ChatResponses.CourtRecommendation;
import com.goalguard.backend.dto.response.chat.ChatResponses.Statistics;
import com.goalguard.backend.dto.response.chat.UserInsight;
import java.util.List;

public interface ChatService {
    int DEFAULT_LIMIT = 5;

    boolean isConfigured();
    boolean isEnabledAccount(long userId);
    RateResult checkRate(String key);
    ChatReply send(long userId, String sessionId, String message, int remaining);
    UserInsight insight(long userId);
    Recommendations recommendations(long userId, int limit);
    List<ChatTurn> history(long userId, String sessionId);
    void clear(long userId, String sessionId);
    boolean isAdministrator(long userId);
    Statistics stats();

    record RateResult(int remaining, long retryAfter) {}
    record Recommendations(List<CourtRecommendation> courts, boolean cached) {}
}
