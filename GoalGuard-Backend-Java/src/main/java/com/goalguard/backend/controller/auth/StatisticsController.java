package com.goalguard.backend.controller.auth;

import com.goalguard.backend.base.response.BaseResponse;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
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
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public class StatisticsController {
    private final StatisticsService service;

    @GetMapping(ApiRoutes.STATISTICS_DASHBOARD)
    BaseResponse<DashboardResponse> dashboard() {
        return BaseResponse.success(service.dashboard());
    }

    @GetMapping(ApiRoutes.STATISTICS_COURT_AND_SERVICE_COUNTS)
    BaseResponse<CourtServiceCountsResponse> courtAndServiceCounts() {
        return BaseResponse.success(service.courtAndServiceCounts());
    }

    @GetMapping(ApiRoutes.STATISTICS_CUSTOMER_AND_BOOKING_COUNTS)
    BaseResponse<CustomerBookingCountsResponse> customerAndBookingCounts() {
        return BaseResponse.success(service.customerAndBookingCounts());
    }

    @GetMapping(ApiRoutes.STATISTICS_REVENUE)
    BaseResponse<RevenueResponse> revenue() {
        return BaseResponse.success(service.revenue());
    }

    @GetMapping(ApiRoutes.STATISTICS_FOR_USER)
    BaseResponse<UserStatisticsResponse> forUser(@PathVariable long userId) {
        return BaseResponse.success(service.forUser(userId));
    }
}
