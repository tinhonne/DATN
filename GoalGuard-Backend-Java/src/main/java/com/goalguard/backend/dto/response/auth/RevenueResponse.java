package com.goalguard.backend.dto.response.auth;

import java.util.List;

public record RevenueResponse(List<DailyRevenueResponse> revenueByDay, List<MonthlyRevenueResponse> revenueByMonth,
               List<AnnualRevenueResponse> revenueByYear) {
}
