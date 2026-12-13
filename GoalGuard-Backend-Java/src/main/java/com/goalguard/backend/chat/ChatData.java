package com.goalguard.backend.chat;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class ChatData {
    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate namedJdbc;

    ChatData(JdbcTemplate jdbc, NamedParameterJdbcTemplate namedJdbc) {
        this.jdbc = jdbc;
        this.namedJdbc = namedJdbc;
    }

    Optional<ChatProfile> profile(long userId) {
        return jdbc.query("SELECT username, age, gender FROM users WHERE id = ?",
            (row, index) -> new ChatProfile(row.getString("username"),
                row.getObject("age", Integer.class), row.getString("gender")), userId)
            .stream().findFirst();
    }

    boolean isAdministrator(long userId) {
        return !jdbc.queryForList("SELECT id FROM users WHERE id = ? AND role = 'isAdmin'", Long.class, userId)
            .isEmpty();
    }

    UserInsight insight(long userId) {
        List<Booking> bookings = jdbc.query("""
            SELECT c.price, c.id_field_types, f.type AS field_type, c.id_areas, a.name AS area_name,
                   HOUR(b.start_time) AS start_hour
            FROM bookings b
            LEFT JOIN courts c ON b.court_id = c.id
            LEFT JOIN field_types f ON c.id_field_types = f.id
            LEFT JOIN areas a ON c.id_areas = a.id
            WHERE b.user_id = ? AND b.status IN ('approved', 'final')
            ORDER BY b.booking_date DESC, b.id DESC
            """, (row, index) -> new Booking(
                Objects.requireNonNullElse(row.getBigDecimal("price"), BigDecimal.ZERO),
                choice(row.getLong("id_field_types"), row.getString("field_type")),
                choice(row.getLong("id_areas"), row.getString("area_name")),
                TimeSlot.fromHour(row.getInt("start_hour"))), userId);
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

        UserInsight.RatingPattern ratings = jdbc.queryForObject("""
            SELECT COUNT(*) AS review_count, COALESCE(ROUND(AVG(rating), 2), 0) AS avg_rating
            FROM reviews WHERE id_customer = ?
            """, (row, index) -> {
                double rating = row.getDouble("avg_rating");
                return new UserInsight.RatingPattern(rating, row.getLong("review_count"), rating >= 4);
            }, userId);
        List<UserInsight.RatedCourt> favorites = ratedCourts(userId, true);
        List<UserInsight.RatedCourt> avoided = ratedCourts(userId, false);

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

    List<Map<String, Object>> recommendations(UserInsight.Technical preferences, int limit) {
        StringBuilder where = new StringBuilder("""
            c.status = 'active' AND c.approval_status = 'approved'
            AND c.price BETWEEN :minPrice AND :maxPrice
            """);
        BigDecimal lower = preferences.priceRange().min().max(BigDecimal.ZERO);
        BigDecimal upper = preferences.priceRange().max();
        MapSqlParameterSource parameters = new MapSqlParameterSource("minPrice", lower)
            .addValue("maxPrice", upper.signum() == 0 ? UserInsight.MAX_PRICE : upper.max(lower))
            .addValue("limit", limit);
        addCourtFilter(where, parameters, " AND c.id_field_types IN (:fieldTypes)", "fieldTypes",
            preferences.preferredFieldTypeIds());
        addCourtFilter(where, parameters, " AND c.id_areas IN (:areas)", "areas",
            preferences.preferredAreaIds());
        addCourtFilter(where, parameters, " AND c.id NOT IN (:avoided)", "avoided",
            preferences.avoidedCourtIds());

        return namedJdbc.query("""
            SELECT c.id, c.name, c.price, c.description, c.image, c.id_areas, c.id_field_types,
                   a.name AS area_name, f.type AS field_type,
                   COALESCE(AVG(r.rating), 0) AS avg_rating, COUNT(r.id_reviews) AS review_count
            FROM courts c
            LEFT JOIN areas a ON c.id_areas = a.id
            LEFT JOIN field_types f ON c.id_field_types = f.id
            LEFT JOIN reviews r ON c.id = r.id_courts
            WHERE
            """ + where + """
             GROUP BY c.id, c.name, c.price, c.description, c.image, c.id_areas, c.id_field_types, a.name, f.type
            ORDER BY avg_rating DESC, review_count DESC, c.price ASC, c.id ASC
            LIMIT :limit
            """, parameters, (row, index) -> {
                Map<String, Object> court = new LinkedHashMap<>();
                court.put("id", row.getLong("id"));
                court.put("name", row.getString("name"));
                court.put("price", row.getString("price"));
                court.put("description", row.getString("description"));
                court.put("image", row.getString("image"));
                court.put("id_areas", row.getObject("id_areas"));
                court.put("id_field_types", row.getObject("id_field_types"));
                court.put("area_name", row.getString("area_name"));
                court.put("field_type", row.getString("field_type"));
                court.put("avg_rating", row.getString("avg_rating"));
                court.put("review_count", row.getLong("review_count"));
                return court;
            });
    }

    private List<UserInsight.RatedCourt> ratedCourts(long userId, boolean favorites) {
        String condition = favorites ? "r.rating >= 4" : "r.rating <= 2";
        return jdbc.query("""
            SELECT r.id_courts, c.name, AVG(r.rating) AS avg_rating
            FROM reviews r LEFT JOIN courts c ON c.id = r.id_courts
            WHERE r.id_customer = ? AND
            """ + condition + """
             GROUP BY r.id_courts, c.name ORDER BY r.id_courts
            """, (row, index) -> new UserInsight.RatedCourt(
                row.getLong("id_courts"), row.getString("name"), row.getDouble("avg_rating")), userId);
    }

    private void addCourtFilter(StringBuilder where, MapSqlParameterSource params,
                                String condition, String paramName, List<Long> values) {
        if (!values.isEmpty()) {
            where.append(condition);
            params.addValue(paramName, values);
        }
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

record ChatProfile(String username, Integer age, String gender) {}
