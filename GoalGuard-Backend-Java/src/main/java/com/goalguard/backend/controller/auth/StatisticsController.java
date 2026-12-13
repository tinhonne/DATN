package com.goalguard.backend.controller.auth;

import com.goalguard.backend.service.auth.StatisticsService;
import com.goalguard.backend.dto.response.auth.DashboardResponse;
import com.goalguard.backend.dto.response.auth.CourtServiceCountsResponse;
import com.goalguard.backend.dto.response.auth.CustomerBookingCountsResponse;
import com.goalguard.backend.dto.response.auth.RevenueResponse;
import com.goalguard.backend.dto.response.auth.UserStatisticsResponse;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class StatisticsController {
    private final StatisticsService service;

    StatisticsController(StatisticsService service) {
        this.service = service;
    }

    @GetMapping("/dashboard/statistics")
    DashboardResponse dashboard() {
        return service.dashboard();
    }

    @GetMapping("/statistics/count-courts-services")
    CourtServiceCountsResponse courtAndServiceCounts() {
        return service.courtAndServiceCounts();
    }

    @GetMapping("/statistics/count-customers-bookings")
    CustomerBookingCountsResponse customerAndBookingCounts() {
        return service.customerAndBookingCounts();
    }

    @GetMapping("/statistics/revenue-statistics")
    RevenueResponse revenue() {
        return service.revenue();
    }

    @GetMapping("/statistics/{userId}")
    UserStatisticsResponse forUser(@PathVariable long userId) {
        return service.forUser(userId);
    }
}
