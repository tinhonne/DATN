package com.goalguard.backend.chat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

@Service
class ChatService {
    static final int DEFAULT_LIMIT = 5;
    private static final Logger LOG = LoggerFactory.getLogger(ChatService.class);
    private final ChatData db;
    private final ChatState state;
    private final ChatPrompt prompts;
    private final GeminiChatClient gemini;

    ChatService(ChatData db, ChatState state, ChatPrompt prompts, GeminiChatClient gemini) {
        this.db = db;
        this.state = state;
        this.prompts = prompts;
        this.gemini = gemini;
    }

    boolean isConfigured() {
        return gemini.isConfigured();
    }

    ChatState.RateResult checkRate(String key) {
        return state.checkRate(key);
    }

    ChatReply send(ChatState.SessionKey key, String message, int remaining) {
        ChatProfile profile = key.userId() == 0 ? null : db.profile(key.userId()).orElse(null);
        if (key.userId() > 0 && profile == null) {
            return null;
        }

        UserInsight insight = insight(key.userId());
        List<Map<String, Object>> courts;
        try {
            courts = recommendations(key.userId(), DEFAULT_LIMIT, insight).courts();
        } catch (DataAccessException ex) {
            LOG.warn("Chatbot court recommendations unavailable due to a database error");
            courts = List.of();
        }

        ChatState.Session session = state.session(key);
        String reply;
        boolean apiError = false;
        synchronized (session) {
            List<ChatState.ChatTurn> messages = new ArrayList<>(session.history());
            ChatPrompt.Guidance guidance = prompts.instructions(message, messages.isEmpty(),
                session, profile, insight, courts);
            messages.add(new ChatState.ChatTurn("user", message));
            try {
                reply = gemini.reply(guidance.instructions(), messages);
            } catch (RestClientException | IllegalStateException ex) {
                LOG.warn("Gemini chatbot response unavailable ({})", ex.getClass().getSimpleName());
                reply = prompts.fallback(guidance.phase(), courts);
                apiError = true;
            }
            if (guidance.phase() == ChatPrompt.Phase.ASK_DEMOGRAPHIC) {
                session.markDemographicAsked();
            }
            session.add(message, reply);
        }

        UserContext userContext = profile == null ? null : new UserContext(profile.username(),
            profile.age(), profile.gender(), insight.bookingStats().totalBookings());
        return new ChatReply(reply, Instant.now(), userContext, courts.size(), remaining, apiError);
    }

    UserInsight insight(long userId) {
        if (userId == 0) {
            return UserInsight.empty();
        }
        try {
            return db.insight(userId);
        } catch (DataAccessException ex) {
            LOG.warn("Chatbot insights unavailable due to a database error");
            return UserInsight.empty();
        }
    }

    Recommendations recommendations(long userId, int limit, UserInsight knownInsight) {
        var key = new ChatState.RecommendationKey(userId, limit);
        List<Map<String, Object>> cached = state.cachedRecommendations(key);
        if (cached != null) {
            return new Recommendations(cached, true);
        }
        UserInsight insight = knownInsight == null ? insight(userId) : knownInsight;
        List<Map<String, Object>> courts = db.recommendations(insight._technical(), limit);
        state.cacheRecommendations(key, courts);
        return new Recommendations(courts, false);
    }

    List<ChatState.ChatTurn> history(ChatState.SessionKey key) {
        ChatState.Session session = state.existingSession(key);
        return session == null ? List.of() : session.history();
    }

    void clear(ChatState.SessionKey key) {
        ChatState.Session session = state.existingSession(key);
        if (session != null) {
            session.clear();
        }
    }

    boolean isAdministrator(long userId) {
        return db.isAdministrator(userId);
    }

    Map<String, Object> stats() {
        return state.stats();
    }

    record Recommendations(List<Map<String, Object>> courts, boolean cached) {}
    record UserContext(String username, Integer age, String gender, int totalBookings) {}
    record ChatReply(String reply, Instant timestamp, UserContext userContext, int recommendationsCount,
                     int rateLimitRemaining, boolean hasApiError) {}
}
