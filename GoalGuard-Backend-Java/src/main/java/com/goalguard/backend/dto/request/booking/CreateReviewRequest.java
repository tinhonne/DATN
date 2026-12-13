package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateReviewRequest(
    @NotNull(message = "Điểm đánh giá không được để trống")
    @Min(value = 1, message = "Điểm đánh giá phải từ 1 đến 5")
    @Max(value = 5, message = "Điểm đánh giá phải từ 1 đến 5")
    Integer rating,

    @JsonProperty("id_customer")
    @Positive(message = "Mã khách hàng phải lớn hơn 0")
    @NotNull(message = "Mã khách hàng không được để trống")
    Integer customerId,

    @JsonProperty("id_courts")
    @Positive(message = "Mã sân phải lớn hơn 0")
    @NotNull(message = "Mã sân không được để trống")
    Integer courtId,

    @JsonProperty("review_text")
    String reviewText
) {}
