package com.goalguard.backend.dto.request.order;

import java.math.BigDecimal;

public record PlaceOrderRequest(Long userId, Long courtId, Long productId, Integer quantity, BigDecimal totalPrice,
                                String paymentMethod) {}
