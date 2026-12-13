package com.goalguard.backend.chat;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

final class ChatDtos {
    private ChatDtos() {}

    record SendRequest(String message, String sessionId, Long userId) {}
    record ClearHistoryRequest(String sessionId) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Response<T>(boolean status, String message, T data) {
        static <T> Response<T> success(String message, T data) {
            return new Response<>(true, message, data);
        }

        static Response<Void> failure(String message) {
            return new Response<>(false, message, null);
        }
    }

    record History(String sessionId, int messageCount, List<ChatState.ChatTurn> messages) {}
    record LoginRequired(boolean requireLogin) {}
    record RateLimit(long retryAfter) {}
    record Statistics(CacheStats cacheStats, RateStats rateLimitStats, int conversationHistoryCount) {}
    record CacheStats(long totalCachedUsers, long ttlSeconds, List<CachedUser> details) {}
    record CachedUser(String userId, int cachedCount, long ageSeconds, boolean isExpired) {}
    record RateStats(int totalTrackedSessions, int maxMessagesPerMinute, List<RateWindowStats> details) {}
    record RateWindowStats(int messagesSinceMinute, boolean isBlocked, long blockedUntilSeconds) {}

    record CourtRecommendation(
        long id, String name, String price, String description, String image,
        @JsonProperty("id_areas") Integer areaId,
        @JsonProperty("id_field_types") Integer fieldTypeId,
        @JsonProperty("area_name") String areaName,
        @JsonProperty("field_type") String fieldType,
        @JsonProperty("avg_rating") String averageRating,
        @JsonProperty("review_count") long reviewCount
    ) {}
}
