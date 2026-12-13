package com.goalguard.backend.chat;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.util.List;

record UserInsight(BookingStats bookingStats, String preferredFieldType, String preferredArea,
                   String preferredTimeSlot, RatingPattern ratingPattern, List<RatedCourt> favoriteCourts,
                   List<RatedCourt> avoidedCourts, Technical _technical) {
    static final BigDecimal MAX_PRICE = BigDecimal.valueOf(999_999_999);

    static UserInsight empty() {
        return new UserInsight(new BookingStats(0, "Chưa có dữ liệu"), "Tất cả loại sân",
            "Tất cả khu vực", "Bất kỳ lúc nào", new RatingPattern(0, 0, false), List.of(), List.of(),
            new Technical(List.of(), List.of(), new PriceRange(BigDecimal.ZERO, MAX_PRICE, null, null), List.of()));
    }

    record BookingStats(int totalBookings, String averageSpending) {}
    record RatingPattern(double averageRating, long totalReviews, boolean isSelective) {}
    record RatedCourt(long id, String name, double avgRating) {}
    @JsonInclude(JsonInclude.Include.NON_NULL)
    record PriceRange(BigDecimal min, BigDecimal max, Long average, String typical) {}
    record Technical(List<Long> preferredFieldTypeIds, List<Long> preferredAreaIds, PriceRange priceRange,
                     List<Long> avoidedCourtIds) {}
}
