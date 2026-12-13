package com.goalguard.backend.dto.response.chat;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;

public final class ChatResponses {
    private ChatResponses() {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Response<T>(boolean status, String message, T data) {
        public static <T> Response<T> success(String message, T data) {
            return new Response<>(true, message, data);
        }

        public static Response<Void> failure(String message) {
            return new Response<>(false, message, null);
        }
    }

    public record History(String sessionId, int messageCount, List<ChatTurn> messages) {}
    public record LoginRequired(boolean requireLogin) {}
    public record RateLimit(long retryAfter) {}
    public record Statistics(CacheStats cacheStats, RateStats rateLimitStats, int conversationHistoryCount) {}
    public record CacheStats(long totalCachedUsers, long ttlSeconds, List<CachedUser> details) {}
    public record CachedUser(String userId, int cachedCount, long ageSeconds, boolean isExpired) {}
    public record RateStats(int totalTrackedSessions, int maxMessagesPerMinute, List<RateWindowStats> details) {}
    public record RateWindowStats(int messagesSinceMinute, boolean isBlocked, long blockedUntilSeconds) {}

    public record CourtRecommendation(
        long id, String name, String price, String description, String image,
        @JsonProperty("id_areas") Integer areaId,
        @JsonProperty("id_field_types") Integer fieldTypeId,
        @JsonProperty("area_name") String areaName,
        @JsonProperty("field_type") String fieldType,
        @JsonProperty("avg_rating") String averageRating,
        @JsonProperty("review_count") long reviewCount
    ) {}

    public record ChatTurn(String role, List<Part> parts) {
        public ChatTurn(String role, String text) {
            this(role, List.of(new Part(text)));
        }
    }

    public record Part(String text) {}
    public record UserContext(String username, Integer age, String gender, int totalBookings) {}
    public record ChatReply(String reply, Instant timestamp, UserContext userContext, int recommendationsCount,
                            int rateLimitRemaining, boolean hasApiError) {}
}
