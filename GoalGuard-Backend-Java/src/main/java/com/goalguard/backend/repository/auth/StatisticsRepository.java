package com.goalguard.backend.repository.auth;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import com.goalguard.backend.dto.response.auth.CourtServiceCountsResponse;
import com.goalguard.backend.dto.response.auth.CustomerBookingCountsResponse;
import com.goalguard.backend.dto.response.auth.DailyRevenueResponse;
import com.goalguard.backend.dto.response.auth.MonthlyRevenueResponse;
import com.goalguard.backend.dto.response.auth.AnnualRevenueResponse;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class StatisticsRepository {
    private final JdbcTemplate jdbc;

    public CourtServiceCountsResponse courtAndServiceCounts() {
        return new CourtServiceCountsResponse(count("SELECT COUNT(*) FROM courts"), count("SELECT COUNT(*) FROM products"));
    }

    public CustomerBookingCountsResponse customerAndBookingCounts() {
        return new CustomerBookingCountsResponse(
            count("SELECT COUNT(DISTINCT user_id) FROM bookings"), count("SELECT COUNT(*) FROM bookings WHERE NOT (status <=> 'cancelled_by_customer')"));
    }

    public List<DailyRevenueResponse> dailyRevenue() {
        return jdbc.query("""
            SELECT DATE(booking_date) AS date, SUM(total_amount) AS totalRevenue
            FROM bookings WHERE NOT (status <=> 'cancelled_by_customer') GROUP BY DATE(booking_date)
            """, (row, number) -> new DailyRevenueResponse(row.getDate("date"), amount(row.getBigDecimal("totalRevenue"))));
    }

    public List<MonthlyRevenueResponse> monthlyRevenue() {
        return jdbc.query("""
            SELECT YEAR(booking_date) AS year, MONTH(booking_date) AS month, SUM(total_amount) AS totalRevenue
            FROM bookings WHERE NOT (status <=> 'cancelled_by_customer') GROUP BY YEAR(booking_date), MONTH(booking_date)
            """, (row, number) -> new MonthlyRevenueResponse(
            row.getInt("year"), row.getInt("month"), amount(row.getBigDecimal("totalRevenue"))));
    }

    public List<AnnualRevenueResponse> annualRevenue() {
        return jdbc.query("""
            SELECT YEAR(booking_date) AS year, SUM(total_amount) AS totalRevenue
            FROM bookings WHERE NOT (status <=> 'cancelled_by_customer') GROUP BY YEAR(booking_date)
            """, (row, number) -> new AnnualRevenueResponse(row.getInt("year"), amount(row.getBigDecimal("totalRevenue"))));
    }

    public List<Map<String, Object>> bookings(long userId) {
        return jdbc.query("""
            SELECT bookings.*, courts.* FROM bookings
            INNER JOIN courts ON bookings.court_id = courts.id WHERE courts.id_users = ? AND NOT (bookings.status <=> 'cancelled_by_customer')
            """, (resultSet, rowNumber) -> {
            Map<String, Object> row = new LinkedHashMap<>();
            var metadata = resultSet.getMetaData();
            for (int index = 1; index <= metadata.getColumnCount(); index++) {
                row.put(metadata.getColumnLabel(index), resultSet.getObject(index));
            }
            return row;
        }, userId);
    }

    public List<Map<String, Object>> orders(long userId) {
        return jdbc.queryForList("SELECT * FROM orders WHERE user_id = ?", userId);
    }

    public List<Map<String, Object>> tournaments(long userId) {
        return jdbc.queryForList("SELECT * FROM tournaments WHERE id_users = ?", userId);
    }

    public List<Map<String, Object>> products(long userId) {
        return jdbc.queryForList("SELECT * FROM products WHERE id_user = ?", userId);
    }

    public List<Map<String, Object>> courts(long userId) {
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
