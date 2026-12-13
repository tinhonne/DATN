package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record DeleteCustomerReviewRequest(
    @JsonProperty("id_customer")
    @Positive(message = "Mã khách hàng phải lớn hơn 0")
    @NotNull(message = "Mã khách hàng không được để trống")
    Integer customerId
) {}
