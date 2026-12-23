package com.goalguard.backend.dto.response.chat;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.goalguard.backend.chat.ChatBookingDraft;
import java.time.Instant;
import java.util.List;

public final class ChatResponses {
    private ChatResponses() {}

    public record History(String sessionId, int messageCount, List<ChatTurn> messages) {}
    public record LoginRequired(boolean requireLogin) {}
    public record RateLimit(long retryAfter) {}
    public record Statistics(CacheStats cacheStats, RateStats rateLimitStats, int conversationHistoryCount, AiUsage aiUsage) {
        public Statistics(CacheStats cacheStats, RateStats rateLimitStats, int conversationHistoryCount) {
            this(cacheStats,rateLimitStats,conversationHistoryCount,null);
        }
    }
    public record AiUsage(long providerCalls, long failedCalls, long rejectedCalls, long promptTokens, long completionTokens,
        int requestsLastMinute, long requestsToday, int maxRequestsPerMinute, int maxRequestsPerDay, long cooldownSecondsRemaining) {}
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

    public record ChatTurn(String role, List<Part> parts, List<ChatCourtCard> courts, @JsonIgnore ChatBookingDraft bookingDraft) {
        public ChatTurn(String role, List<Part> parts, List<ChatCourtCard> courts) {
            this(role, parts, courts, null);
        }
        public ChatTurn(String role, String text) {
            this(role, List.of(new Part(text)), List.of(), null);
        }
    }

    public record Part(String text) {}
    public record UserContext(String username, Integer age, String gender, int totalBookings) {}
    public record ChatReply(String reply, Instant timestamp, UserContext userContext, int recommendationsCount,
                            int rateLimitRemaining, boolean hasApiError, List<ChatCourtCard> courts,
                            int rateLimitMax, int rateLimitWindowSeconds) {
        public ChatReply(String reply, Instant timestamp, UserContext userContext, int recommendationsCount,
                         int rateLimitRemaining, boolean hasApiError) {
            this(reply, timestamp, userContext, recommendationsCount, rateLimitRemaining, hasApiError, List.of(), 10, 60);
        }
    }
}
