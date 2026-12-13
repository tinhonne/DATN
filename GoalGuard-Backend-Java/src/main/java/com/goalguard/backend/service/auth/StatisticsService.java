package com.goalguard.backend.service.auth;

import com.goalguard.backend.dto.response.auth.DashboardResponse;
import com.goalguard.backend.dto.response.auth.CourtServiceCountsResponse;
import com.goalguard.backend.dto.response.auth.CustomerBookingCountsResponse;
import com.goalguard.backend.dto.response.auth.RevenueResponse;
import com.goalguard.backend.dto.response.auth.UserStatisticsResponse;

public interface StatisticsService {
    DashboardResponse dashboard();

    CourtServiceCountsResponse courtAndServiceCounts();

    CustomerBookingCountsResponse customerAndBookingCounts();

    RevenueResponse revenue();

    UserStatisticsResponse forUser(long userId);
}
