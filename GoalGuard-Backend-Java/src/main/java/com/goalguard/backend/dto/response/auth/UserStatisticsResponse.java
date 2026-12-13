package com.goalguard.backend.dto.response.auth;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Map;

public record UserStatisticsResponse(@JsonInclude(JsonInclude.Include.NON_NULL) UserResponse user,
                      List<Map<String, Object>> bookings, List<Map<String, Object>> orders,
                      List<Map<String, Object>> tournaments, List<Map<String, Object>> products,
                      List<Map<String, Object>> courts) {
}
