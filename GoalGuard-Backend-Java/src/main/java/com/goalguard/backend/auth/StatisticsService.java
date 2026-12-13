package com.goalguard.backend.auth;

import org.springframework.stereotype.Service;

import static com.goalguard.backend.auth.StatisticsDtos.*;

@Service
class StatisticsService {
    private final UserRepository users;
    private final StatisticsRepository reports;

    StatisticsService(UserRepository users, StatisticsRepository reports) {
        this.users = users;
        this.reports = reports;
    }

    Dashboard dashboard() {
        return new Dashboard(users.count());
    }

    CourtServiceCounts courtAndServiceCounts() {
        return reports.courtAndServiceCounts();
    }

    CustomerBookingCounts customerAndBookingCounts() {
        return reports.customerAndBookingCounts();
    }

    Revenue revenue() {
        return new Revenue(reports.dailyRevenue(), reports.monthlyRevenue(), reports.annualRevenue());
    }

    UserStatistics forUser(long userId) {
        var user = users.findById(userId).map(AccountDtos.UserView::from).orElse(null);
        return new UserStatistics(user, reports.bookings(userId), reports.orders(userId), reports.tournaments(userId),
            reports.products(userId), reports.courts(userId));
    }
}
