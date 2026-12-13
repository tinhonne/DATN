package com.goalguard.backend.auth;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.sql.Date;
import java.util.List;
import java.util.Map;

final class StatisticsDtos {
    private StatisticsDtos() {
    }

    record Dashboard(long userCount) {
    }

    record CourtServiceCounts(long totalCourts, long totalServices) {
    }

    record CustomerBookingCounts(long totalCustomers, long totalBookings) {
    }

    record DailyRevenue(Date date, String totalRevenue) {
    }

    record MonthlyRevenue(int year, int month, String totalRevenue) {
    }

    record AnnualRevenue(int year, String totalRevenue) {
    }

    record Revenue(List<DailyRevenue> revenueByDay, List<MonthlyRevenue> revenueByMonth,
                   List<AnnualRevenue> revenueByYear) {
    }

    record UserStatistics(@JsonInclude(JsonInclude.Include.NON_NULL) AccountDtos.UserView user,
                          List<Map<String, Object>> bookings, List<Map<String, Object>> orders,
                          List<Map<String, Object>> tournaments, List<Map<String, Object>> products,
                          List<Map<String, Object>> courts) {
    }
}
