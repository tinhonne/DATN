package com.goalguard.backend.controller.auth;

import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.service.auth.StatisticsService;
import com.goalguard.backend.dto.response.auth.DashboardResponse;
import com.goalguard.backend.dto.response.auth.CourtServiceCountsResponse;
import com.goalguard.backend.dto.response.auth.CustomerBookingCountsResponse;
import com.goalguard.backend.dto.response.auth.RevenueResponse;
import com.goalguard.backend.dto.response.auth.UserStatisticsResponse;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StatisticsController {
    private final StatisticsService service;

    StatisticsController(StatisticsService service) {
        this.service = service;
    }

    @GetMapping(ApiRoutes.STATISTICS_DASHBOARD)
    DashboardResponse dashboard() {
        return service.dashboard();
    }

    @GetMapping(ApiRoutes.STATISTICS_COURT_AND_SERVICE_COUNTS)
    CourtServiceCountsResponse courtAndServiceCounts() {
        return service.courtAndServiceCounts();
    }

    @GetMapping(ApiRoutes.STATISTICS_CUSTOMER_AND_BOOKING_COUNTS)
    CustomerBookingCountsResponse customerAndBookingCounts() {
        return service.customerAndBookingCounts();
    }

    @GetMapping(ApiRoutes.STATISTICS_REVENUE)
    RevenueResponse revenue() {
        return service.revenue();
    }

    @GetMapping(ApiRoutes.STATISTICS_FOR_USER)
    UserStatisticsResponse forUser(@PathVariable long userId) {
        return service.forUser(userId);
    }
}
