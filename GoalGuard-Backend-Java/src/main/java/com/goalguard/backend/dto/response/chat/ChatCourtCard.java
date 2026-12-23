package com.goalguard.backend.dto.response.chat;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record ChatCourtCard(long id, String name, String area, String sport,
    BigDecimal hourlyPrice, String image, BigDecimal averageRating, long reviewCount,
    LocalDate bookingDate, LocalTime startTime, LocalTime endTime, boolean availabilityChecked,
    List<String> recommendationReasons, BigDecimal estimatedCourtCost) {
    public ChatCourtCard {
        recommendationReasons = recommendationReasons == null ? List.of() : List.copyOf(recommendationReasons);
        // The SQL prices/ratings have two decimal places; MySQL JSON can normalize 150000.00 to 150000.0.
        hourlyPrice = decimal(hourlyPrice);
        averageRating = decimal(averageRating);
        estimatedCourtCost = decimal(estimatedCourtCost);
    }

    private static BigDecimal decimal(BigDecimal value) { return value==null?null:value.setScale(2,RoundingMode.HALF_UP); }

    public ChatCourtCard(long id, String name, String area, String sport, BigDecimal hourlyPrice, String image,
        BigDecimal averageRating, long reviewCount, LocalDate bookingDate, LocalTime startTime, LocalTime endTime,
        boolean availabilityChecked) {
        this(id,name,area,sport,hourlyPrice,image,averageRating,reviewCount,bookingDate,startTime,endTime,availabilityChecked,List.of(),null);
    }
}
