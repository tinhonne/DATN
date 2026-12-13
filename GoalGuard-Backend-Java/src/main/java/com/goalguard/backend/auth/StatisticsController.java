package com.goalguard.backend.auth;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.goalguard.backend.auth.StatisticsDtos.*;

@RestController
@RequestMapping("/api")
class StatisticsController {
    private final StatisticsService service;

    StatisticsController(StatisticsService service) {
        this.service = service;
    }

    @GetMapping("/dashboard/statistics")
    Dashboard dashboard() {
        return service.dashboard();
    }

    @GetMapping("/statistics/count-courts-services")
    CourtServiceCounts courtAndServiceCounts() {
        return service.courtAndServiceCounts();
    }

    @GetMapping("/statistics/count-customers-bookings")
    CustomerBookingCounts customerAndBookingCounts() {
        return service.customerAndBookingCounts();
    }

    @GetMapping("/statistics/revenue-statistics")
    Revenue revenue() {
        return service.revenue();
    }

    @GetMapping("/statistics/{userId}")
    UserStatistics forUser(@PathVariable long userId) {
        return service.forUser(userId);
    }
}
