package com.goalguard.backend.repository.chat;

import com.goalguard.backend.dto.response.chat.ChatResponses.CourtRecommendation;
import com.goalguard.backend.dto.response.chat.UserInsight;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.hibernate.Session;
import org.hibernate.query.NativeQuery;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public class ChatRepository {
    private final EntityManager entityManager;

    ChatRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public Optional<ChatProfile> profile(long userId) {
        return entityManager.createQuery("""
            SELECT new com.goalguard.backend.repository.chat.ChatProfile(u.username, u.age, u.gender)
            FROM UserEntity u WHERE u.id = :id
            """, ChatProfile.class).setParameter("id", userId).getResultList().stream().findFirst();
    }

    public boolean isAdministrator(long userId) {
        return entityManager.createQuery("""
            SELECT COUNT(u) FROM UserEntity u WHERE u.id = :id AND u.role = 'isAdmin'
            """, Long.class).setParameter("id", userId).getSingleResult() > 0;
    }

    public List<BookingFacts> completedBookings(long userId) {
        return query("""
            SELECT c.price, c.id_field_types, f.type AS field_type, c.id_areas, a.name AS area_name,
                   HOUR(b.start_time) AS start_hour
            FROM bookings b
            LEFT JOIN courts c ON b.court_id = c.id
            LEFT JOIN field_types f ON c.id_field_types = f.id
            LEFT JOIN areas a ON c.id_areas = a.id
            WHERE b.user_id = :userId AND b.status IN ('approved', 'final')
            ORDER BY b.booking_date DESC, b.id DESC
            """).setParameter("userId", userId).getResultList().stream()
            .map(row -> new BookingFacts(Objects.requireNonNullElse((BigDecimal) row[0], BigDecimal.ZERO),
                row[1] == null ? 0 : ((Number) row[1]).longValue(), (String) row[2],
                row[3] == null ? 0 : ((Number) row[3]).longValue(), (String) row[4],
                ((Number) row[5]).intValue()))
            .toList();
    }

    public RatingFacts ratingFacts(long userId) {
        Object[] row = query("""
            SELECT COUNT(*) AS review_count, COALESCE(ROUND(AVG(rating), 2), 0) AS avg_rating
            FROM reviews WHERE id_customer = :userId
            """).setParameter("userId", userId).getSingleResult();
        return new RatingFacts(((Number) row[0]).longValue(), ((Number) row[1]).doubleValue());
    }

    public List<UserInsight.RatedCourt> ratedCourts(long userId, boolean favorites) {
        String condition = favorites ? "r.rating >= 4" : "r.rating <= 2";
        return query("""
            SELECT r.id_courts, c.name, AVG(r.rating) AS avg_rating
            FROM reviews r LEFT JOIN courts c ON c.id = r.id_courts
            WHERE r.id_customer = :userId AND
            """ + condition + """
             GROUP BY r.id_courts, c.name ORDER BY r.id_courts
            """).setParameter("userId", userId).getResultList().stream()
            .map(row -> new UserInsight.RatedCourt(((Number) row[0]).longValue(), (String) row[1],
                ((Number) row[2]).doubleValue()))
            .toList();
    }

    public List<CourtRecommendation> recommendations(UserInsight.Technical preferences, int limit) {
        StringBuilder where = new StringBuilder("""
            c.deleted_at IS NULL AND c.status = 'active' AND c.approval_status = 'approved'
            AND c.price BETWEEN :minPrice AND :maxPrice
            """);
        List<Long> fieldTypes = preferences.preferredFieldTypeIds();
        List<Long> areas = preferences.preferredAreaIds();
        List<Long> avoided = preferences.avoidedCourtIds();
        if (!fieldTypes.isEmpty()) {
            where.append(" AND c.id_field_types IN (:fieldTypes)");
        }
        if (!areas.isEmpty()) {
            where.append(" AND c.id_areas IN (:areas)");
        }
        if (!avoided.isEmpty()) {
            where.append(" AND c.id NOT IN (:avoided)");
        }

        BigDecimal lower = preferences.priceRange().min().max(BigDecimal.ZERO);
        BigDecimal upper = preferences.priceRange().max();
        NativeQuery<Object[]> result = query("""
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
            """).setParameter("minPrice", lower)
            .setParameter("maxPrice", upper.signum() == 0 ? UserInsight.MAX_PRICE : upper.max(lower))
            .setMaxResults(limit);
        if (!fieldTypes.isEmpty()) {
            result.setParameterList("fieldTypes", fieldTypes);
        }
        if (!areas.isEmpty()) {
            result.setParameterList("areas", areas);
        }
        if (!avoided.isEmpty()) {
            result.setParameterList("avoided", avoided);
        }
        return result.getResultList().stream()
            .map(row -> new CourtRecommendation(((Number) row[0]).longValue(), (String) row[1],
                row[2].toString(), (String) row[3], (String) row[4], ((Number) row[5]).intValue(),
                ((Number) row[6]).intValue(), (String) row[7], (String) row[8], row[9].toString(),
                ((Number) row[10]).longValue()))
            .toList();
    }

    private NativeQuery<Object[]> query(String sql) {
        return entityManager.unwrap(Session.class).createNativeQuery(sql, Object[].class);
    }

    public record BookingFacts(BigDecimal price, long fieldTypeId, String fieldType, long areaId, String area, int hour) {}
    public record RatingFacts(long reviews, double average) {}
}
