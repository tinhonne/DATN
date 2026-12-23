package com.goalguard.backend.repository.chat;

import com.goalguard.backend.projection.chat.ChatProfileProjection;
import com.goalguard.backend.projection.chat.RatingFactsProjection;
import com.goalguard.backend.projection.chat.BookingFactsProjection;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import com.goalguard.backend.dto.response.chat.UserInsight;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.hibernate.Session;
import org.hibernate.query.NativeQuery;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class ChatRepository {
    private final EntityManager entityManager;

    public Optional<ChatProfileProjection> profile(long userId) {
        return entityManager.createQuery("""
            SELECT new com.goalguard.backend.projection.chat.ChatProfileProjection(u.username, u.age, u.gender)
            FROM UserEntity u WHERE u.id = :id
            """, ChatProfileProjection.class).setParameter("id", userId).getResultList().stream().findFirst();
    }

    public boolean isAdministrator(long userId) {
        return entityManager.createQuery("""
            SELECT COUNT(u) FROM UserEntity u WHERE u.id = :id AND u.role = 'isAdmin'
            """, Long.class).setParameter("id", userId).getSingleResult() > 0;
    }

    public boolean isEnabledAccount(long userId) {
        return entityManager.createQuery("""
            SELECT COUNT(u) FROM UserEntity u WHERE u.id = :id
              AND u.role IN ('isClient', 'isSeller', 'isAdmin') AND LOWER(COALESCE(u.status, '')) <> 'noactive'
            """, Long.class).setParameter("id", userId).getSingleResult() > 0;
    }

    public List<BookingFactsProjection> completedBookings(long userId, LocalDateTime now) {
        return query("""
            SELECT CASE WHEN b.total_amount > 0 AND TIME_TO_SEC(TIMEDIFF(b.end_time,b.start_time)) > 0
                        THEN b.total_amount * 3600 / TIME_TO_SEC(TIMEDIFF(b.end_time,b.start_time)) END AS paid_hourly_price,
                   c.id_field_types, f.type AS field_type, c.id_areas, a.name AS area_name,
                   HOUR(b.start_time) AS start_hour
            FROM bookings b
            LEFT JOIN courts c ON b.court_id = c.id
            LEFT JOIN field_types f ON c.id_field_types = f.id
            LEFT JOIN areas a ON c.id_areas = a.id
            WHERE b.user_id = :userId AND b.status IN ('approved', 'final')
              AND TIMESTAMP(b.booking_date,b.end_time) <= :now
            ORDER BY b.booking_date DESC, b.id DESC
            """).setParameter("userId", userId).setParameter("now",now).getResultList().stream()
            .map(row -> new BookingFactsProjection(row[0]==null?null:new BigDecimal(row[0].toString()),
                row[1] == null ? 0 : ((Number) row[1]).longValue(), (String) row[2],
                row[3] == null ? 0 : ((Number) row[3]).longValue(), (String) row[4],
                ((Number) row[5]).intValue()))
            .toList();
    }

    public RatingFactsProjection ratingFacts(long userId) {
        Object[] row = query("""
            SELECT COUNT(*) AS review_count, COALESCE(ROUND(AVG(rating), 2), 0) AS avg_rating
            FROM reviews WHERE id_customer = :userId
            """).setParameter("userId", userId).getSingleResult();
        return new RatingFactsProjection(((Number) row[0]).longValue(), ((Number) row[1]).doubleValue());
    }

    public List<UserInsight.RatedCourt> ratedCourts(long userId, boolean favorites) {
        String condition = favorites ? "AVG(r.rating) >= 4" : "AVG(r.rating) <= 2";
        return query("""
            SELECT r.id_courts, c.name, AVG(r.rating) AS avg_rating
            FROM reviews r LEFT JOIN courts c ON c.id = r.id_courts
            WHERE r.id_customer = :userId
            GROUP BY r.id_courts, c.name HAVING
            """ + condition + " ORDER BY r.id_courts").setParameter("userId", userId).getResultList().stream()
            .map(row -> new UserInsight.RatedCourt(((Number) row[0]).longValue(), (String) row[1],
                ((Number) row[2]).doubleValue()))
            .toList();
    }

    private NativeQuery<Object[]> query(String sql) {
        return entityManager.unwrap(Session.class).createNativeQuery(sql, Object[].class);
    }
}
