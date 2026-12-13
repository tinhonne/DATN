package com.goalguard.backend.service.impl.auth;

import com.goalguard.backend.service.auth.StatisticsService;
import com.goalguard.backend.dto.response.auth.DashboardResponse;
import com.goalguard.backend.dto.response.auth.CourtServiceCountsResponse;
import com.goalguard.backend.dto.response.auth.CustomerBookingCountsResponse;
import com.goalguard.backend.dto.response.auth.RevenueResponse;
import com.goalguard.backend.dto.response.auth.UserStatisticsResponse;
import com.goalguard.backend.repository.auth.UserRepository;
import com.goalguard.backend.repository.auth.StatisticsRepository;

import org.springframework.stereotype.Service;

@Service
class StatisticsServiceImpl implements StatisticsService {
    private final UserRepository users;
    private final StatisticsRepository reports;

    StatisticsServiceImpl(UserRepository users, StatisticsRepository reports) {
        this.users = users;
        this.reports = reports;
    }

    @Override
    public DashboardResponse dashboard() {
        return new DashboardResponse(users.count());
    }

    @Override
    public CourtServiceCountsResponse courtAndServiceCounts() {
        return reports.courtAndServiceCounts();
    }

    @Override
    public CustomerBookingCountsResponse customerAndBookingCounts() {
        return reports.customerAndBookingCounts();
    }

    @Override
    public RevenueResponse revenue() {
        return new RevenueResponse(reports.dailyRevenue(), reports.monthlyRevenue(), reports.annualRevenue());
    }

    @Override
    public UserStatisticsResponse forUser(long userId) {
        var user = users.findById(userId).map(AccountMapper::toUserResponse).orElse(null);
        return new UserStatisticsResponse(user, reports.bookings(userId), reports.orders(userId), reports.tournaments(userId),
            reports.products(userId), reports.courts(userId));
    }
}
