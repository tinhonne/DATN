package com.goalguard.backend.dto.response.chat;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.util.List;

public record UserInsight(BookingStats bookingStats, String preferredFieldType, String preferredArea,
                   String preferredTimeSlot, RatingPattern ratingPattern, List<RatedCourt> favoriteCourts,
                   List<RatedCourt> avoidedCourts, Technical _technical) {
    public static final BigDecimal MAX_PRICE = BigDecimal.valueOf(999_999_999);

    public static UserInsight empty() {
        return new UserInsight(new BookingStats(0, "Chưa có dữ liệu"), "Tất cả loại sân",
            "Tất cả khu vực", "Bất kỳ lúc nào", new RatingPattern(0, 0, false), List.of(), List.of(),
            new Technical(List.of(), List.of(), new PriceRange(BigDecimal.ZERO, MAX_PRICE, null, null), List.of()));
    }

    public record BookingStats(int totalBookings, String averageSpending) {}
    public record RatingPattern(double averageRating, long totalReviews, boolean isSelective) {}
    public record RatedCourt(long id, String name, double avgRating) {}
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record PriceRange(BigDecimal min, BigDecimal max, Long average, String typical) {}
    public record Technical(List<Long> preferredFieldTypeIds, List<Long> preferredAreaIds, PriceRange priceRange,
                     List<Long> avoidedCourtIds) {}
}
