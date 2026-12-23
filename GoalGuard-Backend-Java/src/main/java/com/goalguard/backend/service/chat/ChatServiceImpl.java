package com.goalguard.backend.service.chat;

import com.goalguard.backend.projection.chat.RatingFactsProjection;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import com.goalguard.backend.chat.ChatState;
import com.goalguard.backend.chat.ChatCatalogQuestions;
import com.goalguard.backend.chat.ChatBookingFlow;
import com.goalguard.backend.chat.ChatBookingDraft;
import com.goalguard.backend.chat.ChatPrompt;
import com.goalguard.backend.integration.ai.AiClient;
import com.goalguard.backend.integration.ai.ChatAiLimitException;
import com.goalguard.backend.chat.ChatTools;
import com.goalguard.backend.config.ChatProperties;
import com.goalguard.backend.repository.chat.ChatToolRepository;
import com.goalguard.backend.dto.response.chat.ChatCourtCard;
import com.goalguard.backend.dto.response.chat.ChatResponses.ChatReply;
import com.goalguard.backend.dto.response.chat.ChatResponses.ChatTurn;
import com.goalguard.backend.dto.response.chat.ChatResponses.CourtRecommendation;
import com.goalguard.backend.dto.response.chat.ChatResponses.Statistics;
import com.goalguard.backend.dto.response.chat.ChatResponses.UserContext;
import com.goalguard.backend.dto.response.chat.UserInsight;
import com.goalguard.backend.dto.request.chat.CourtAdviceCriteria;
import com.goalguard.backend.projection.chat.ChatProfileProjection;
import com.goalguard.backend.repository.chat.ChatRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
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


@Service
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class ChatServiceImpl implements ChatService {
    private static final Logger LOG = LoggerFactory.getLogger(ChatServiceImpl.class);
    private final ChatRepository repository;
    private final ChatState state;
    private final ChatPrompt prompts;
    private final AiClient ai;
    private final ChatProperties properties;
    private final ChatToolRepository toolRepository;
    private final ChatHistoryService historyService;

    @Override
    public boolean isConfigured() {
        return ai.isConfigured();
    }

    @Override
    public boolean isEnabledAccount(long userId) {
        return repository.isEnabledAccount(userId);
    }

    @Override
    public RateResult checkRate(String key) {
        return state.checkRate(key);
    }

    @Override
    public ChatReply send(long userId, String sessionId, String message, int remaining) {
        ChatProfileProjection profile = userId == 0 ? null : repository.profile(userId).orElse(null);
        if (userId > 0 && profile == null) return null;
        UserInsight insight = insight(userId);
        synchronized (state.lock(userId, sessionId)) {
            List<ChatTurn> messages = new ArrayList<>(historyService.history(userId, sessionId, properties.memoryLimit()));
            ChatBookingDraft previousDraft=messages.isEmpty()?null:messages.get(messages.size()-1).bookingDraft();
            messages.add(new ChatTurn("user", message));
            ChatTools tools = new ChatTools(toolRepository, properties, userId, insight);
            String reply;
            boolean apiError = false;
            List<ChatCourtCard> cards;
            ChatBookingDraft draft=null;
            try {
                if (ChatCatalogQuestions.matches(message)) {
                    reply = ChatCatalogQuestions.answer(tools.browseCourts());
                } else if (ChatCatalogQuestions.recommends(message)) {
                    reply=tools.recommendCourts().message();
                } else {
                    var guided=ChatBookingFlow.handle(message,previousDraft,tools,LocalDateTime.now(properties.zoneId()));
                    if (guided!=null) {
                        reply=guided.reply();
                        draft=guided.draft();
                    } else {
                        reply=ai.reply(prompts.instructions(insight),messages,tools);
                        draft=tools.getBookingDraft();
                    }
                }
                cards = tools.getCards();
            } catch (RuntimeException ex) {
                // Do not send exception details or credentials to the client.
                Throwable cause = ex;
                for (int depth = 0; depth < 8 && cause.getCause() != null && cause.getCause() != cause; depth++) {
                    cause = cause.getCause();
                }
                LOG.warn("Chatbot unavailable (error={}, cause={})", ex.getClass().getSimpleName(), cause.getClass().getSimpleName());
                cards = tools.getCards();
                reply = tools.getFallbackReply()!=null ? tools.getFallbackReply() : ex instanceof ChatAiLimitException
                    ? "Trợ lý AI đang tạm hết hạn mức. Tôi vẫn có thể gợi ý sân dựa trên sở thích của bạn; bạn có thể gửi ‘Gợi ý sân cho tôi’ hoặc dùng trang tìm sân với điều kiện đã chọn."
                    : cards.isEmpty() ? "Trợ lý đang gặp sự cố. Bạn vui lòng thử lại sau."
                    : "Trợ lý chưa thể trả lời đầy đủ. Bạn có thể xem kết quả tra cứu sân bên dưới.";
                draft=tools.getBookingDraft()!=null?tools.getBookingDraft():previousDraft;
                apiError = true;
            }
            if (draft==null) historyService.append(userId, sessionId, message, reply, cards);
            else historyService.append(userId, sessionId, message, reply, cards,draft);
            UserContext context = profile == null ? null : new UserContext(profile.username(), null, null,
                insight.bookingStats().totalBookings());
            return new ChatReply(reply, Instant.now(), context, cards.size(), remaining, apiError, cards,
                properties.rateMaxMessages(), properties.rateWindowSeconds());
        }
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
        UserInsight insight = knownInsight == null ? insight(userId) : knownInsight;
        List<CourtRecommendation> courts = toolRepository.adviseCourts(CourtAdviceCriteria.unrestricted(),insight,Math.min(limit,properties.searchLimit()))
            .stream().map(candidate->{
                var c=candidate.court();
                return new CourtRecommendation(c.id(),c.name(),c.hourlyPrice().toPlainString(),candidate.description(),c.image(),
                    Math.toIntExact(candidate.areaId()),Math.toIntExact(candidate.fieldTypeId()),c.area(),c.sport(),c.averageRating().toPlainString(),c.reviewCount());
            }).toList();
        return new Recommendations(courts, false);
    }

    @Override
    public List<ChatTurn> history(long userId, String sessionId) {
        return historyService.history(userId, sessionId, properties.historyLimit());
    }

    @Override
    public void clear(long userId, String sessionId) {
        synchronized (state.lock(userId, sessionId)) {
            historyService.clear(userId, sessionId);
        }
    }

    @Override
    public boolean isAdministrator(long userId) {
        return repository.isAdministrator(userId);
    }

    @Override
    public Statistics stats() {
        var stats = state.stats();
        return new Statistics(stats.cacheStats(), stats.rateLimitStats(), historyService.conversationCount(),ai.usage());
    }

    private UserInsight buildInsight(long userId) {
        List<Booking> bookings = repository.completedBookings(userId,LocalDateTime.now(properties.zoneId())).stream()
            .map(booking -> new Booking(booking.price(), choice(booking.fieldTypeId(), booking.fieldType()),
                choice(booking.areaId(), booking.area()), TimeSlot.fromHour(booking.hour())))
            .toList();
        List<Choice> fields = ranked(bookings.stream().map(Booking::fieldType).toList(), 3);
        List<Choice> areas = ranked(bookings.stream().map(Booking::area).toList(), 3);
        List<TimeSlot> slots = ranked(bookings.stream().map(Booking::slot).toList(), 1);
        List<BigDecimal> prices = bookings.stream().map(Booking::price).filter(Objects::nonNull).toList();
        Long average = prices.isEmpty()?null:prices.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
            .divide(BigDecimal.valueOf(prices.size()), 0, RoundingMode.HALF_UP).longValue();
        UserInsight.PriceRange pricesUsed = average==null?new UserInsight.PriceRange(BigDecimal.ZERO,UserInsight.MAX_PRICE,null,null):new UserInsight.PriceRange(
            prices.stream().min(Comparator.naturalOrder()).orElseThrow(),
            prices.stream().max(Comparator.naturalOrder()).orElseThrow(),
            average, typicalPrice(average));

        RatingFactsProjection rating = repository.ratingFacts(userId);
        var ratings = new UserInsight.RatingPattern(rating.average(), rating.reviews(), rating.average() >= 4);
        if (bookings.isEmpty() && rating.reviews()==0) return UserInsight.empty();
        List<UserInsight.RatedCourt> favorites = rating.reviews()==0?List.of():repository.ratedCourts(userId, true);
        List<UserInsight.RatedCourt> avoided = rating.reviews()==0?List.of():repository.ratedCourts(userId, false);

        return new UserInsight(
            new UserInsight.BookingStats(bookings.size(), average==null?"Chưa có dữ liệu":average + "đ/giờ (" + pricesUsed.typical() + ")"),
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
