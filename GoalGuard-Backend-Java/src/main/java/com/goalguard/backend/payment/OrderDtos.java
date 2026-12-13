package com.goalguard.backend.payment;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.math.BigDecimal;

final class OrderDtos {
    private OrderDtos() {}

    record PlaceRequest(Long userId, Long courtId, Long productId, Integer quantity, BigDecimal totalPrice,
                        String paymentMethod) {}

    record StatusRequest(String status) {}

    record Placed(String message, Long orderId) {}

    record Message(String message) {}

    record StatusResult(boolean success) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    record Detail(Long id, Long userId, Long courtId, Long productId, Integer quantity, String totalPrice,
                  String paymentMethod, String createdAt, String status) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    record History(@JsonUnwrapped Detail order, String courtName, String productName) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    record ByOwner(@JsonUnwrapped Detail order, String userName, String phone, String productName) {}
}
