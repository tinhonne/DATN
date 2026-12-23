package com.goalguard.backend.repository.booking;

import lombok.RequiredArgsConstructor;
import com.goalguard.backend.dto.response.booking.CourtCancellationNotice;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class BookingRepository {
    private static final DateTimeFormatter ISO_MILLIS =
        new DateTimeFormatterBuilder().appendInstant(3).toFormatter();
    private static final String SELECT_WITH_CUSTOMER_AND_OWNER = """
        SELECT b.*, c.name AS court_name, customer.username AS user_name,
               customer.phone AS phone, owner.username AS owner_name
        FROM bookings b
        INNER JOIN courts c ON b.court_id = c.id
        INNER JOIN users customer ON b.user_id = customer.id
        INNER JOIN users owner ON c.id_users = owner.id
        """;
    private static final String SELECT_COURTS = """
        SELECT c.*, f.type AS field_type, a.name AS area, u.username AS user_name,
               r.avg_rating, COALESCE(r.review_count, 0) AS review_count,
               COALESCE(b.booking_count, 0) AS booking_count
        FROM courts c
        LEFT JOIN field_types f ON c.id_field_types = f.id
        LEFT JOIN areas a ON c.id_areas = a.id
        LEFT JOIN users u ON c.id_users = u.id
        LEFT JOIN (
            SELECT id_courts, ROUND(AVG(rating), 1) AS avg_rating, COUNT(*) AS review_count
            FROM reviews GROUP BY id_courts
        ) r ON c.id = r.id_courts
        LEFT JOIN (
            SELECT court_id, COUNT(*) AS booking_count FROM bookings WHERE NOT (status <=> 'cancelled_by_customer') GROUP BY court_id
        ) b ON c.id = b.court_id
        """;
    private static final String SELECT_PRODUCTS = """
        SELECT p.*, u.username AS user_name, pt.name AS product_type_name
        FROM products p
        INNER JOIN users u ON p.id_user = u.id
        INNER JOIN product_types pt ON p.id_product_type = pt.id
        """;
    private static final String UPCOMING_BOOKINGS = """
        court_id = ? AND (booking_date > ? OR (booking_date = ? AND end_time > ?))
          AND COALESCE(status, 'pending') IN ('pending', 'approved', 'final')
        """;
    private final JdbcTemplate jdbc;

    public boolean bookingOverlaps(Object courtId, LocalDate date, LocalTime start, LocalTime end) {
        // A locking read observes the previously committed reservation even at REPEATABLE READ.
        return !rows("""
            SELECT id FROM bookings
            WHERE court_id = ? AND booking_date = ?
              AND start_time < ? AND end_time > ? AND NOT (status <=> 'cancelled_by_court') AND NOT (status <=> 'cancelled_by_customer')
            LIMIT 1
            FOR UPDATE
            """, courtId, date, end, start).isEmpty();
    }

    public List<Map<String, Object>> bookingRevenue(String start, String end, String ownerId) {
        String sql = """
            SELECT courts.name AS court_name, COUNT(bookings.id) AS booking_count,
                   SUM(bookings.total_amount) AS total_revenue
            FROM bookings INNER JOIN courts ON bookings.court_id = courts.id
            WHERE bookings.booking_date BETWEEN ? AND ? AND NOT (bookings.status <=> 'cancelled_by_customer')
            """;
        if (ownerId != null && !ownerId.isEmpty()) {
            return rows(sql + " AND courts.id_users = ? GROUP BY courts.name", start, end, ownerId);
        }
        return rows(sql + " GROUP BY courts.name", start, end);
    }

    public List<Map<String, Object>> bookingHistory(String userId) {
        return rows("""
            SELECT bookings.*, courts.name
            FROM bookings INNER JOIN courts ON bookings.court_id = courts.id
            WHERE bookings.user_id = ?
            """, userId);
    }

    public List<Map<String, Object>> bookingsByCourt(String courtId) {
        return rows("SELECT * FROM bookings WHERE court_id = ? AND NOT (status <=> 'cancelled_by_court') AND NOT (status <=> 'cancelled_by_customer')", courtId);
    }

    public List<Map<String, Object>> bookingsByUser(String userId) {
        return rows(SELECT_WITH_CUSTOMER_AND_OWNER + " WHERE b.user_id = ?", userId);
    }

    public List<Map<String, Object>> bookingsByCourtOwner(String userId) {
        return rows(SELECT_WITH_CUSTOMER_AND_OWNER + " WHERE c.id_users = ?", userId);
    }

    public List<Map<String, Object>> bookingById(String id) {
        return rows("""
            SELECT b.*, c.name AS court_name, customer.username AS user_name, owner.username AS owner_name
            FROM bookings b
            INNER JOIN courts c ON b.court_id = c.id
            INNER JOIN users customer ON b.user_id = customer.id
            INNER JOIN users owner ON c.id_users = owner.id
            WHERE b.id = ?
            """, id);
    }

    public int cancelCustomerBooking(String id, long userId, LocalDateTime now) {
        return update("""
            UPDATE bookings SET status='cancelled_by_customer'
            WHERE id=? AND user_id=? AND status IN ('pending','approved')
              AND TIMESTAMP(booking_date,start_time)>?
            """, id,userId,now);
    }

    public boolean bookingBelongsToOwner(String id, long ownerId) {
        return !rows("""
            SELECT b.id FROM bookings b JOIN courts c ON c.id=b.court_id
            WHERE b.id=? AND c.id_users=? FOR UPDATE
            """, id,ownerId).isEmpty();
    }

    public int deleteBooking(String id) {
        return update("DELETE FROM bookings WHERE id = ? AND NOT (status <=> 'cancelled_by_court') AND NOT (status <=> 'cancelled_by_customer')", id);
    }

    public int updateBookingStatus(String id, Object status) {
        return update("UPDATE bookings SET status = ? WHERE id = ? AND NOT (status <=> 'cancelled_by_court') AND NOT (status <=> 'cancelled_by_customer')", status, id);
    }

    public List<CourtCancellationNotice> courtCancellations(long userId) {
        return jdbc.query("""
            SELECT b.id, c.name, b.booking_date, b.start_time, b.end_time,
                   b.status_before_court_cancellation
            FROM bookings b JOIN courts c ON c.id = b.court_id
            WHERE b.user_id = ? AND b.status = 'cancelled_by_court' AND c.deleted_at IS NOT NULL
            ORDER BY c.deleted_at DESC, b.id DESC
            LIMIT 30
            """, (rs, row) -> new CourtCancellationNotice(rs.getInt(1), rs.getString(2), rs.getString(3),
                rs.getString(4), rs.getString(5), "final".equalsIgnoreCase(rs.getString(6))), userId);
    }

    public List<Map<String, Object>> catalogs(String table) {
        return rows("SELECT * FROM " + table);
    }

    public List<Map<String, Object>> searchCatalog(String table, String column, String pattern) {
        return rows("SELECT * FROM " + table + " WHERE " + column + " LIKE ?", pattern);
    }

    public List<Map<String, Object>> catalogById(String table, String id) {
        return rows("SELECT * FROM " + table + " WHERE id = ?", id);
    }

    public boolean catalogNameExists(String table, String column, Object name, String excludedId) {
        return nameExists(table, column, name, excludedId);
    }

    public void updateCatalog(String table, String column, String id, Object name) {
        update("UPDATE " + table + " SET " + column + " = ? WHERE id = ?", name, id);
    }

    public void deleteCatalog(String table, String id) {
        update("DELETE FROM " + table + " WHERE id = ?", id);
    }

    public List<Map<String, Object>> courts() {
        return rows(SELECT_COURTS + " WHERE c.deleted_at IS NULL");
    }

    public List<Map<String, Object>> courtById(String id) {
        return rows(SELECT_COURTS + " WHERE c.id = ? AND c.deleted_at IS NULL", id);
    }

    public List<Map<String, Object>> searchCourts(String keyword) {
        return rows("SELECT * FROM courts WHERE name LIKE ? AND deleted_at IS NULL", keyword);
    }

    public List<Map<String, Object>> courtsByUser(String userId) {
        return rows(SELECT_COURTS + " WHERE c.id_users = ? AND c.deleted_at IS NULL", userId);
    }

    public List<Map<String, Object>> courtsByArea(String areaId) {
        return rows(SELECT_COURTS + " WHERE c.id_areas = ? AND c.deleted_at IS NULL", areaId);
    }

    public boolean courtNameExists(Object name, String excludedId) {
        String sql = "SELECT id FROM courts WHERE name = ? AND deleted_at IS NULL";
        return excludedId == null
            ? !rows(sql + " LIMIT 1", name).isEmpty()
            : !rows(sql + " AND id <> ? LIMIT 1", name, excludedId).isEmpty();
    }

    public void updateCourt(String id, Map<String, Object> changes) {
        updateColumns("courts", id, changes);
    }

    public void updateCourtApproval(String id, Object approval) {
        update("UPDATE courts SET approval_status = ? WHERE id = ? AND deleted_at IS NULL", approval, id);
    }

    public boolean isAdministrator(long userId) {
        Integer matches = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE id = ? AND role = 'isAdmin'",
            Integer.class, userId);
        return matches != null && matches > 0;
    }

    public boolean lockActiveCourt(int courtId) {
        return !rows("SELECT id FROM courts WHERE id = ? AND deleted_at IS NULL FOR UPDATE", courtId).isEmpty();
    }

    public List<String> lockUpcomingBookingStatuses(int courtId, LocalDateTime now) {
        return jdbc.queryForList("SELECT COALESCE(status, 'pending') FROM bookings WHERE " + UPCOMING_BOOKINGS
            + " FOR UPDATE", String.class, courtId, now.toLocalDate(), now.toLocalDate(), now.toLocalTime());
    }

    public void cancelUpcomingBookings(int courtId, LocalDateTime now) {
        update("""
            UPDATE bookings
            SET status_before_court_cancellation = COALESCE(status, 'pending'), status = 'cancelled_by_court'
            WHERE
            """ + UPCOMING_BOOKINGS, courtId, now.toLocalDate(), now.toLocalDate(), now.toLocalTime());
    }

    public void softDeleteCourt(int courtId, LocalDateTime now) {
        update("UPDATE courts SET deleted_at = ? WHERE id = ?", now, courtId);
    }

    public List<Map<String, Object>> products() {
        return rows(SELECT_PRODUCTS);
    }

    public List<Map<String, Object>> productById(String id) {
        return rows(SELECT_PRODUCTS + " WHERE p.id = ?", id);
    }

    public List<Map<String, Object>> productsByUser(String userId) {
        return rows(SELECT_PRODUCTS + " WHERE p.id_user = ?", userId);
    }

    public List<Map<String, Object>> searchProducts(String keyword) {
        return rows("SELECT * FROM products WHERE name LIKE ?", keyword);
    }

    public List<Map<String, Object>> productColumns(String id) {
        return rows("SELECT * FROM products WHERE id = ?", id);
    }

    public boolean productNameExists(Object name, String excludedId) {
        return nameExists("products", "name", name, excludedId);
    }

    public void updateProduct(String id, Map<String, Object> changes) {
        updateColumns("products", id, changes);
    }

    public void deleteProduct(String id) {
        update("DELETE FROM products WHERE id = ?", id);
    }

    public List<Map<String, Object>> residenceRules() {
        return rows("SELECT * FROM residence_rules");
    }

    public List<Map<String, Object>> searchResidenceRules(String keyword) {
        return rows("SELECT * FROM residence_rules WHERE title LIKE ? OR content LIKE ?", keyword, keyword);
    }

    public List<Map<String, Object>> residenceRuleById(String id) {
        return rows("SELECT * FROM residence_rules WHERE id = ?", id);
    }

    public void updateResidenceRule(String id, Object title, Object content) {
        update("UPDATE residence_rules SET title = ?, content = ? WHERE id = ?", title, content, id);
    }

    public void deleteResidenceRule(String id) {
        update("DELETE FROM residence_rules WHERE id = ?", id);
    }

    public List<Map<String, Object>> reviews() {
        return rows("""
            SELECT r.id_reviews, r.rating, r.review_text, r.id_customer, r.id_courts,
                   r.created_at, u.username AS user_name
            FROM reviews r LEFT JOIN users u ON r.id_customer = u.id
            ORDER BY r.id_reviews DESC
            """);
    }

    public boolean courtExists(String id) {
        return !rows("SELECT id FROM courts WHERE id = ? AND deleted_at IS NULL", id).isEmpty();
    }

    public List<Map<String, Object>> reviewsByCourt(String courtId) {
        return rows("""
            SELECT r.*, u.username AS user_name, u.image AS user_avatar
            FROM reviews r LEFT JOIN users u ON r.id_customer = u.id
            WHERE r.id_courts = ?
            ORDER BY r.created_at DESC
            """, courtId);
    }

    public int updateReview(String id, Object rating, Object reviewText, Object customerId) {
        return update("""
            UPDATE reviews SET rating = ?, review_text = ?
            WHERE id_reviews = ? AND id_customer = ?
            """, rating, reviewText, id, customerId);
    }

    public int deleteReview(String id) {
        return update("DELETE FROM reviews WHERE id_reviews = ?", id);
    }

    public int deleteCustomerReview(String id, Object customerId) {
        return update("DELETE FROM reviews WHERE id_reviews = ? AND id_customer = ?", id, customerId);
    }

    private List<Map<String, Object>> rows(String sql, Object... args) {
        return jdbc.query(sql, (rs, rowNumber) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            var metadata = rs.getMetaData();
            for (int column = 1; column <= metadata.getColumnCount(); column++) {
                Object value = switch (metadata.getColumnType(column)) {
                    case Types.DECIMAL, Types.NUMERIC, Types.TIME -> rs.getString(column);
                    case Types.DATE, Types.TIMESTAMP, Types.TIMESTAMP_WITH_TIMEZONE -> {
                        var timestamp = rs.getTimestamp(column);
                        yield timestamp == null ? null : ISO_MILLIS.format(timestamp.toInstant());
                    }
                    default -> rs.getObject(column);
                };
                row.put(metadata.getColumnLabel(column), value);
            }
            return row;
        }, args);
    }

    private int update(String sql, Object... args) {
        return jdbc.update(sql, args);
    }

    private boolean nameExists(String table, String column, Object name, String excludedId) {
        String sql = "SELECT id FROM " + table + " WHERE " + column + " = ?";
        if (excludedId == null) {
            return !rows(sql + " LIMIT 1", name).isEmpty();
        }
        return !rows(sql + " AND id <> ? LIMIT 1", name, excludedId).isEmpty();
    }

    private void updateColumns(String table, String id, Map<String, Object> values) {
        String assignments = values.keySet().stream().map(column -> column + " = ?")
            .collect(Collectors.joining(", "));
        List<Object> arguments = new ArrayList<>(values.values());
        arguments.add(id);
        update("UPDATE " + table + " SET " + assignments + " WHERE id = ?", arguments.toArray());
    }
}
