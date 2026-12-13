package com.goalguard.backend.dto.response.order;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

public final class OrderResponses {
    private OrderResponses() {}

    public record Placed(String message, Long orderId) {}

    public record Message(String message) {}

    public record StatusResult(boolean success) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Detail(Long id, Long userId, Long courtId, Long productId, Integer quantity, String totalPrice,
                  String paymentMethod, String createdAt, String status) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record History(@JsonUnwrapped Detail order, String courtName, String productName) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ByOwner(@JsonUnwrapped Detail order, String userName, String phone, String productName) {}
}
