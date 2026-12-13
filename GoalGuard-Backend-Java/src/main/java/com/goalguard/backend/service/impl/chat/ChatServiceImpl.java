package com.goalguard.backend.service.impl.chat;

import com.goalguard.backend.chat.GeminiChatClient;
import com.goalguard.backend.dto.response.chat.ChatResponses.ChatReply;
import com.goalguard.backend.dto.response.chat.ChatResponses.ChatTurn;
import com.goalguard.backend.dto.response.chat.ChatResponses.CourtRecommendation;
import com.goalguard.backend.dto.response.chat.ChatResponses.Statistics;
import com.goalguard.backend.dto.response.chat.ChatResponses.UserContext;
import com.goalguard.backend.dto.response.chat.UserInsight;
import com.goalguard.backend.repository.chat.ChatProfile;
import com.goalguard.backend.repository.chat.ChatRepository;
import com.goalguard.backend.service.chat.ChatService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;
import org.springframework.web.client.RestClientException;

@Service
class ChatServiceImpl implements ChatService {
    private static final Logger LOG = LoggerFactory.getLogger(ChatServiceImpl.class);
    private final ChatRepository repository;
    private final ChatState state;
    private final ChatPrompt prompts;
    private final GeminiChatClient gemini;

    ChatServiceImpl(ChatRepository repository, ChatState state, ChatPrompt prompts, GeminiChatClient gemini) {
        this.repository = repository;
        this.state = state;
        this.prompts = prompts;
        this.gemini = gemini;
    }

    @Override
    public boolean isConfigured() {
        return gemini.isConfigured();
    }

    @Override
    public RateResult checkRate(String key) {
        return state.checkRate(key);
    }

    @Override
    public ChatReply send(long userId, String sessionId, String message, int remaining) {
        var key = new ChatState.SessionKey(userId, sessionId);
        ChatProfile profile = key.userId() == 0 ? null : repository.profile(key.userId()).orElse(null);
        if (key.userId() > 0 && profile == null) {
            return null;
        }

        UserInsight insight = insight(key.userId());
        List<CourtRecommendation> courts;
        try {
            courts = recommendations(key.userId(), DEFAULT_LIMIT, insight).courts();
        } catch (DataAccessException | TransactionException ex) {
            LOG.warn("Chatbot court recommendations unavailable due to a database error");
            courts = List.of();
        }

        ChatState.Session session = state.session(key);
        String reply;
        boolean apiError = false;
        synchronized (session) {
            List<ChatTurn> messages = new ArrayList<>(session.history());
            ChatPrompt.Guidance guidance = prompts.instructions(message, messages.isEmpty(),
                session, profile, insight, courts);
            messages.add(new ChatTurn("user", message));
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

    @Override
    public UserInsight insight(long userId) {
        if (userId == 0) {
            return UserInsight.empty();
        }
        try {
            return buildInsight(userId);
        } catch (DataAccessException | TransactionException ex) {
            LOG.warn("Chatbot insights unavailable due to a database error");
            return UserInsight.empty();
        }
    }

    @Override
    public Recommendations recommendations(long userId, int limit) {
        return recommendations(userId, limit, null);
    }

    private Recommendations recommendations(long userId, int limit, UserInsight knownInsight) {
        var key = new ChatState.RecommendationKey(userId, limit);
        List<CourtRecommendation> cached = state.cachedRecommendations(key);
        if (cached != null) {
            return new Recommendations(cached, true);
        }
        UserInsight insight = knownInsight == null ? insight(userId) : knownInsight;
        List<CourtRecommendation> courts = repository.recommendations(insight._technical(), limit);
        state.cacheRecommendations(key, courts);
        return new Recommendations(courts, false);
    }

    @Override
    public List<ChatTurn> history(long userId, String sessionId) {
        var key = new ChatState.SessionKey(userId, sessionId);
        ChatState.Session session = state.existingSession(key);
        return session == null ? List.of() : session.history();
    }

    @Override
    public void clear(long userId, String sessionId) {
        var key = new ChatState.SessionKey(userId, sessionId);
        ChatState.Session session = state.existingSession(key);
        if (session != null) {
            session.clear();
        }
    }

    @Override
    public boolean isAdministrator(long userId) {
        return repository.isAdministrator(userId);
    }

    @Override
    public Statistics stats() {
        return state.stats();
    }

    private UserInsight buildInsight(long userId) {
        List<Booking> bookings = repository.completedBookings(userId).stream()
            .map(booking -> new Booking(booking.price(), choice(booking.fieldTypeId(), booking.fieldType()),
                choice(booking.areaId(), booking.area()), TimeSlot.fromHour(booking.hour())))
            .toList();
        if (bookings.isEmpty()) {
            return UserInsight.empty();
        }

        List<Choice> fields = ranked(bookings.stream().map(Booking::fieldType).toList(), 3);
        List<Choice> areas = ranked(bookings.stream().map(Booking::area).toList(), 3);
        List<TimeSlot> slots = ranked(bookings.stream().map(Booking::slot).toList(), 1);
        List<BigDecimal> prices = bookings.stream().map(Booking::price).toList();
        long average = prices.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
            .divide(BigDecimal.valueOf(prices.size()), 0, RoundingMode.HALF_UP).longValue();
        UserInsight.PriceRange pricesUsed = new UserInsight.PriceRange(
            prices.stream().min(Comparator.naturalOrder()).orElseThrow(),
            prices.stream().max(Comparator.naturalOrder()).orElseThrow(),
            average, typicalPrice(average));

        ChatRepository.RatingFacts rating = repository.ratingFacts(userId);
        var ratings = new UserInsight.RatingPattern(rating.average(), rating.reviews(), rating.average() >= 4);
        List<UserInsight.RatedCourt> favorites = repository.ratedCourts(userId, true);
        List<UserInsight.RatedCourt> avoided = repository.ratedCourts(userId, false);

        return new UserInsight(
            new UserInsight.BookingStats(bookings.size(), average + "đ (" + pricesUsed.typical() + ")"),
            fields.isEmpty() ? "Không xác định" : fields.get(0).name(),
            areas.isEmpty() ? "Không xác định" : areas.get(0).name(),
            slots.isEmpty() ? "Bất kỳ lúc nào" : slots.get(0).label,
            ratings, favorites, avoided,
            new UserInsight.Technical(fields.stream().map(Choice::id).toList(),
                areas.stream().map(Choice::id).toList(), pricesUsed,
                avoided.stream().map(UserInsight.RatedCourt::id).toList()));
    }

    private static Choice choice(long id, String name) {
        return id > 0 && name != null && !name.isEmpty() ? new Choice(id, name) : null;
    }

    private static <T> List<T> ranked(List<T> values, int limit) {
        Map<T, Long> counts = values.stream().filter(Objects::nonNull)
            .collect(Collectors.groupingBy(Function.identity(), LinkedHashMap::new, Collectors.counting()));
        return counts.entrySet().stream().sorted(Map.Entry.<T, Long>comparingByValue().reversed())
            .limit(limit).map(Map.Entry::getKey).toList();
    }

    private static String typicalPrice(long price) {
        if (price < 100_000) {
            return "< 100k";
        }
        if (price < 200_000) {
            return "100k - 200k";
        }
        if (price < 300_000) {
            return "200k - 300k";
        }
        return price < 400_000 ? "300k - 400k" : "> 400k";
    }

    private record Booking(BigDecimal price, Choice fieldType, Choice area, TimeSlot slot) {}
    private record Choice(long id, String name) {}

    private enum TimeSlot {
        MORNING(5, 11, "Buổi sáng (5h - 11h)"),
        AFTERNOON(11, 17, "Buổi chiều (11h - 17h)"),
        EVENING(17, 22, "Buổi tối (17h - 22h)");

        private final int from;
        private final int until;
        private final String label;

        TimeSlot(int from, int until, String label) {
            this.from = from;
            this.until = until;
            this.label = label;
        }

        static TimeSlot fromHour(int hour) {
            for (TimeSlot slot : values()) {
                if (hour >= slot.from && hour < slot.until) {
                    return slot;
                }
            }
            return null;
        }
    }
}
