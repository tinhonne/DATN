package com.goalguard.backend.auth;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.goalguard.backend.auth.StatisticsDtos.*;

@Repository
class StatisticsRepository {
    private final JdbcTemplate jdbc;

    StatisticsRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    CourtServiceCounts courtAndServiceCounts() {
        return new CourtServiceCounts(count("SELECT COUNT(*) FROM courts"), count("SELECT COUNT(*) FROM products"));
    }

    CustomerBookingCounts customerAndBookingCounts() {
        return new CustomerBookingCounts(
            count("SELECT COUNT(DISTINCT user_id) FROM bookings"), count("SELECT COUNT(*) FROM bookings"));
    }

    List<DailyRevenue> dailyRevenue() {
        return jdbc.query("""
            SELECT DATE(booking_date) AS date, SUM(total_amount) AS totalRevenue
            FROM bookings GROUP BY DATE(booking_date)
            """, (row, number) -> new DailyRevenue(row.getDate("date"), amount(row.getBigDecimal("totalRevenue"))));
    }

    List<MonthlyRevenue> monthlyRevenue() {
        return jdbc.query("""
            SELECT YEAR(booking_date) AS year, MONTH(booking_date) AS month, SUM(total_amount) AS totalRevenue
            FROM bookings GROUP BY YEAR(booking_date), MONTH(booking_date)
            """, (row, number) -> new MonthlyRevenue(
            row.getInt("year"), row.getInt("month"), amount(row.getBigDecimal("totalRevenue"))));
    }

    List<AnnualRevenue> annualRevenue() {
        return jdbc.query("""
            SELECT YEAR(booking_date) AS year, SUM(total_amount) AS totalRevenue
            FROM bookings GROUP BY YEAR(booking_date)
            """, (row, number) -> new AnnualRevenue(row.getInt("year"), amount(row.getBigDecimal("totalRevenue"))));
    }

    List<Map<String, Object>> bookings(long userId) {
        return jdbc.query("""
            SELECT bookings.*, courts.* FROM bookings
            INNER JOIN courts ON bookings.court_id = courts.id WHERE courts.id_users = ?
            """, (resultSet, rowNumber) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            var metadata = resultSet.getMetaData();
            for (int index = 1; index <= metadata.getColumnCount(); index++) {
                row.put(metadata.getColumnLabel(index), resultSet.getObject(index));
            }
            return row;
        }, userId);
    }

    List<Map<String, Object>> orders(long userId) {
        return jdbc.queryForList("SELECT * FROM orders WHERE user_id = ?", userId);
    }

    List<Map<String, Object>> tournaments(long userId) {
        return jdbc.queryForList("SELECT * FROM tournaments WHERE id_users = ?", userId);
    }

    List<Map<String, Object>> products(long userId) {
        return jdbc.queryForList("SELECT * FROM products WHERE id_user = ?", userId);
    }

    List<Map<String, Object>> courts(long userId) {
        return jdbc.queryForList("SELECT * FROM courts WHERE id_users = ?", userId);
    }

    private long count(String query) {
        Long count = jdbc.queryForObject(query, Long.class);
        return count == null ? 0 : count;
    }

    private static String amount(BigDecimal amount) {
        return amount == null ? null : amount.toPlainString();
    }
}
