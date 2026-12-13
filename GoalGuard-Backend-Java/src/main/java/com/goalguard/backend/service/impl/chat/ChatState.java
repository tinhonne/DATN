package com.goalguard.backend.service.impl.chat;

import com.goalguard.backend.dto.response.chat.ChatResponses.CacheStats;
import com.goalguard.backend.dto.response.chat.ChatResponses.CachedUser;
import com.goalguard.backend.dto.response.chat.ChatResponses.ChatTurn;
import com.goalguard.backend.dto.response.chat.ChatResponses.CourtRecommendation;
import com.goalguard.backend.dto.response.chat.ChatResponses.RateStats;
import com.goalguard.backend.dto.response.chat.ChatResponses.RateWindowStats;
import com.goalguard.backend.dto.response.chat.ChatResponses.Statistics;
import com.goalguard.backend.service.chat.ChatService.RateResult;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

@Component
class ChatState {
    static final int MAX_MESSAGES = 10;
    static final Duration RATE_WINDOW = Duration.ofMinutes(1);
    static final Duration RECOMMENDATION_TTL = Duration.ofHours(1);
    private static final int MAX_HISTORY = 50;

    private final BoundedStore<SessionKey, Session> sessions = new BoundedStore<>(512, Duration.ofHours(12));
    private final BoundedStore<RecommendationKey, List<CourtRecommendation>> recommendations =
        new BoundedStore<>(256, RECOMMENDATION_TTL);
    private final BoundedStore<String, RateWindow> rates = new BoundedStore<>(4096, Duration.ofMinutes(5));

    Session session(SessionKey key) {
        return sessions.getOrCreate(key, Session::new);
    }

    Session existingSession(SessionKey key) {
        return sessions.get(key);
    }

    List<CourtRecommendation> cachedRecommendations(RecommendationKey key) {
        return recommendations.get(key);
    }

    void cacheRecommendations(RecommendationKey key, List<CourtRecommendation> courts) {
        recommendations.put(key, List.copyOf(courts));
    }

    RateResult checkRate(String key) {
        return rates.getOrCreate(key, RateWindow::new).check(Instant.now());
    }

    Statistics stats() {
        Instant now = Instant.now();
        var cached = recommendations.snapshot();
        var tracked = rates.snapshot();
        var cacheDetails = cached.entrySet().stream().map(entry -> new CachedUser(
            Long.toString(entry.getKey().userId()), entry.getValue().value().size(),
            Duration.between(entry.getValue().createdAt(), now).toSeconds(), false)).toList();
        var rateDetails = tracked.values().stream().map(entry -> entry.value().stats(now)).toList();
        return new Statistics(
            new CacheStats(cached.keySet().stream().map(RecommendationKey::userId).distinct().count(),
                RECOMMENDATION_TTL.toSeconds(), cacheDetails),
            new RateStats(tracked.size(), MAX_MESSAGES, rateDetails), sessions.snapshot().size());
    }

    record SessionKey(long userId, String sessionId) {}
    record RecommendationKey(long userId, int limit) {}
    static final class Session {
        private final Deque<ChatTurn> history = new ArrayDeque<>();
        private boolean askedDemographic;
        private Integer reportedAge;
        private String reportedGender;

        synchronized List<ChatTurn> history() {
            return new ArrayList<>(history);
        }

        synchronized void add(String message, String reply) {
            history.addLast(new ChatTurn("user", message));
            history.addLast(new ChatTurn("model", reply));
            while (history.size() > MAX_HISTORY) {
                history.removeFirst();
            }
        }

        synchronized void clear() {
            history.clear();
            askedDemographic = false;
            reportedAge = null;
            reportedGender = null;
        }

        void demographics(Integer age, String gender) {
            if (age != null) {
                reportedAge = age;
            }
            if (gender != null) {
                reportedGender = gender;
            }
        }

        boolean askedDemographic() {
            return askedDemographic;
        }

        void markDemographicAsked() {
            askedDemographic = true;
        }

        Integer reportedAge() {
            return reportedAge;
        }

        String reportedGender() {
            return reportedGender;
        }
    }

    private static final class RateWindow {
        private final Deque<Instant> events = new ArrayDeque<>();
        private Instant blockedUntil = Instant.EPOCH;

        synchronized RateResult check(Instant now) {
            if (now.isBefore(blockedUntil)) {
                return new RateResult(0, secondsUntil(now));
            }
            removeExpiredEvents(now);
            if (events.size() >= MAX_MESSAGES) {
                blockedUntil = now.plus(RATE_WINDOW);
                return new RateResult(0, RATE_WINDOW.toSeconds());
            }
            events.addLast(now);
            return new RateResult(MAX_MESSAGES - events.size(), 0);
        }

        synchronized RateWindowStats stats(Instant now) {
            removeExpiredEvents(now);
            return new RateWindowStats(events.size(), now.isBefore(blockedUntil), secondsUntil(now));
        }

        private long secondsUntil(Instant now) {
            long milliseconds = Duration.between(now, blockedUntil).toMillis();
            return Math.max(0, (milliseconds + 999) / 1000);
        }

        private void removeExpiredEvents(Instant now) {
            Instant windowStart = now.minus(RATE_WINDOW);
            while (!events.isEmpty() && !events.getFirst().isAfter(windowStart)) {
                events.removeFirst();
            }
        }
    }

    private static final class BoundedStore<K, V> {
        private final Map<K, Entry<V>> entries = new LinkedHashMap<>(16, 0.75f, true);
        private final int capacity;
        private final Duration ttl;

        BoundedStore(int capacity, Duration ttl) {
            this.capacity = capacity;
            this.ttl = ttl;
        }

        synchronized V get(K key) {
            Entry<V> entry = entries.get(key);
            if (entry == null) {
                return null;
            }
            if (!entry.createdAt().plus(ttl).isAfter(Instant.now())) {
                entries.remove(key);
                return null;
            }
            return entry.value();
        }

        synchronized V getOrCreate(K key, Supplier<V> factory) {
            V value = get(key);
            if (value == null) {
                value = factory.get();
                put(key, value);
            }
            return value;
        }

        synchronized void put(K key, V value) {
            pruneExpired();
            entries.put(key, new Entry<>(value, Instant.now()));
            if (entries.size() > capacity) {
                entries.remove(entries.keySet().iterator().next());
            }
        }

        synchronized Map<K, Entry<V>> snapshot() {
            pruneExpired();
            return new LinkedHashMap<>(entries);
        }

        private void pruneExpired() {
            Instant cutoff = Instant.now().minus(ttl);
            entries.values().removeIf(entry -> !entry.createdAt().isAfter(cutoff));
        }
    }

    private record Entry<V>(V value, Instant createdAt) {}
}
