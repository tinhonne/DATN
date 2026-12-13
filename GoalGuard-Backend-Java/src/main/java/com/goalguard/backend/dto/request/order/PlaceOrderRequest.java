package com.goalguard.backend.dto.request.order;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public record PlaceOrderRequest(@NotNull @Positive Long userId, @NotNull @Positive Long courtId, @NotNull @Positive Long productId, @NotNull @Positive Integer quantity, @NotNull @PositiveOrZero BigDecimal totalPrice,
                                String paymentMethod) {}
