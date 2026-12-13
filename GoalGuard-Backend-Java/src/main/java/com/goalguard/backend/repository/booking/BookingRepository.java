package com.goalguard.backend.repository.booking;

import java.sql.Types;
import java.time.LocalDate;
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
            SELECT court_id, COUNT(*) AS booking_count FROM bookings GROUP BY court_id
        ) b ON c.id = b.court_id
        """;
    private static final String SELECT_PRODUCTS = """
        SELECT p.*, u.username AS user_name, pt.name AS product_type_name
        FROM products p
        INNER JOIN users u ON p.id_user = u.id
        INNER JOIN product_types pt ON p.id_product_type = pt.id
        """;
    private final JdbcTemplate jdbc;

    public BookingRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean bookingOverlaps(Object courtId, LocalDate date, LocalTime start, LocalTime end) {
        // A locking read observes the previously committed reservation even at REPEATABLE READ.
        return !rows("""
            SELECT id FROM bookings
            WHERE court_id = ? AND booking_date = ?
              AND start_time < ? AND end_time > ?
            LIMIT 1
            FOR UPDATE
            """, courtId, date, end, start).isEmpty();
    }

    public List<Map<String, Object>> bookingRevenue(String start, String end, String ownerId) {
        String sql = """
            SELECT courts.name AS court_name, COUNT(bookings.id) AS booking_count,
                   SUM(bookings.total_amount) AS total_revenue
            FROM bookings INNER JOIN courts ON bookings.court_id = courts.id
            WHERE bookings.booking_date BETWEEN ? AND ?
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
        return rows("SELECT * FROM bookings WHERE court_id = ?", courtId);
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

    public void deleteBooking(String id) {
        update("DELETE FROM bookings WHERE id = ?", id);
    }

    public void updateBookingStatus(String id, Object status) {
        update("UPDATE bookings SET status = ? WHERE id = ?", status, id);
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
        return rows(SELECT_COURTS);
    }

    public List<Map<String, Object>> courtById(String id) {
        return rows(SELECT_COURTS + " WHERE c.id = ?", id);
    }

    public List<Map<String, Object>> searchCourts(String keyword) {
        return rows("SELECT * FROM courts WHERE name LIKE ?", keyword);
    }

    public List<Map<String, Object>> courtsByUser(String userId) {
        return rows(SELECT_COURTS + " WHERE c.id_users = ?", userId);
    }

    public List<Map<String, Object>> courtsByArea(String areaId) {
        return rows(SELECT_COURTS + " WHERE c.id_areas = ?", areaId);
    }

    public boolean courtNameExists(Object name, String excludedId) {
        return nameExists("courts", "name", name, excludedId);
    }

    public void updateCourt(String id, Map<String, Object> changes) {
        updateColumns("courts", id, changes);
    }

    public void updateCourtApproval(String id, Object approval) {
        update("UPDATE courts SET approval_status = ? WHERE id = ?", approval, id);
    }

    public void deleteCourt(String id) {
        update("DELETE FROM courts WHERE id = ?", id);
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
