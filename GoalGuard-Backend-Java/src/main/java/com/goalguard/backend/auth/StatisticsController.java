package com.goalguard.backend.auth;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
class StatisticsController {
    private final JdbcTemplate jdbc;
    private final AccountQueries accounts;

    StatisticsController(JdbcTemplate jdbc, AccountQueries accounts) {
        this.jdbc = jdbc;
        this.accounts = accounts;
    }

    @GetMapping("/dashboard/statistics")
    Map<String, Long> dashboard() {
        return Map.of("userCount", count("SELECT COUNT(*) FROM users"));
    }

    @GetMapping("/statistics/count-courts-services")
    Map<String, Long> courtAndServiceCounts() {
        return Map.of(
            "totalCourts", count("SELECT COUNT(*) FROM courts"),
            "totalServices", count("SELECT COUNT(*) FROM products"));
    }

    @GetMapping("/statistics/count-customers-bookings")
    Map<String, Long> customerAndBookingCounts() {
        return Map.of(
            "totalCustomers", count("SELECT COUNT(DISTINCT user_id) FROM bookings"),
            "totalBookings", count("SELECT COUNT(*) FROM bookings"));
    }

    @GetMapping("/statistics/revenue-statistics")
    Map<String, Object> revenue() {
        return Map.of(
            "revenueByDay", revenueRows("""
                SELECT DATE(booking_date) AS date, SUM(total_amount) AS totalRevenue
                FROM bookings GROUP BY DATE(booking_date)
                """),
            "revenueByMonth", revenueRows("""
                SELECT YEAR(booking_date) AS year, MONTH(booking_date) AS month, SUM(total_amount) AS totalRevenue
                FROM bookings GROUP BY YEAR(booking_date), MONTH(booking_date)
                """),
            "revenueByYear", revenueRows("""
                SELECT YEAR(booking_date) AS year, SUM(total_amount) AS totalRevenue
                FROM bookings GROUP BY YEAR(booking_date)
                """));
    }

    @GetMapping("/statistics/{userId}")
    Map<String, Object> forUser(@PathVariable long userId) {
        Map<String, Object> result = new LinkedHashMap<>();
        accounts.first("SELECT " + AccountQueries.USER_COLUMNS + " FROM users WHERE id = ?", userId)
            .ifPresent(user -> result.put("user", user));
        result.put("bookings", jdbc.query("""
            SELECT bookings.*, courts.* FROM bookings
            INNER JOIN courts ON bookings.court_id = courts.id WHERE courts.id_users = ?
            """, (resultSet, rowNumber) -> {
                Map<String, Object> row = new LinkedHashMap<>();
                var metadata = resultSet.getMetaData();
                for (int index = 1; index <= metadata.getColumnCount(); index++) {
                    row.put(metadata.getColumnLabel(index), resultSet.getObject(index));
                }
                return row;
            }, userId));
        result.put("orders", jdbc.queryForList("SELECT * FROM orders WHERE user_id = ?", userId));
        result.put("tournaments", jdbc.queryForList("SELECT * FROM tournaments WHERE id_users = ?", userId));
        result.put("products", jdbc.queryForList("SELECT * FROM products WHERE id_user = ?", userId));
        result.put("courts", jdbc.queryForList("SELECT * FROM courts WHERE id_users = ?", userId));
        return result;
    }

    private long count(String query) {
        Long count = jdbc.queryForObject(query, Long.class);
        return count == null ? 0 : count;
    }

    private List<Map<String, Object>> revenueRows(String query) {
        List<Map<String, Object>> rows = jdbc.queryForList(query);
        for (Map<String, Object> row : rows) {
            if (row.get("totalRevenue") instanceof BigDecimal total) {
                row.put("totalRevenue", total.toPlainString());
            }
        }
        return rows;
    }
}
