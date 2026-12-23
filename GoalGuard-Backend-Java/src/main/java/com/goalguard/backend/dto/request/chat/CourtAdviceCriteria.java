package com.goalguard.backend.dto.request.chat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Verified criteria extracted from the current request; preferences are not hard filters. */
public record CourtAdviceCriteria(String sport, String area, String name, String landmark, List<Long> courtIds,
    BigDecimal maxHourlyPrice, BigDecimal totalBudget, Integer durationMinutes, Integer players,
    LocalDate date, LocalTime startTime, LocalTime endTime) {
    public static CourtAdviceCriteria unrestricted() {
        return new CourtAdviceCriteria(null,null,null,null,List.of(),null,null,null,null,null,null,null);
    }
}
