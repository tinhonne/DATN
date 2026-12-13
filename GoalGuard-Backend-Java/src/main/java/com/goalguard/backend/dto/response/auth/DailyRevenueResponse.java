package com.goalguard.backend.dto.response.auth;

import java.sql.Date;

public record DailyRevenueResponse(Date date, String totalRevenue) {
}
