package com.goalguard.backend.dto.request.order;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record PlaceOrderRequest(
    @NotNull(message = "Mã người dùng không được để trống")
    @Positive(message = "Mã người dùng phải lớn hơn 0")
    Long userId,

    @NotNull(message = "Mã sân không được để trống")
    @Positive(message = "Mã sân phải lớn hơn 0")
    Long courtId,

    @NotNull(message = "Mã sản phẩm không được để trống")
    @Positive(message = "Mã sản phẩm phải lớn hơn 0")
    Long productId,

    @NotNull(message = "Số lượng không được để trống")
    @Positive(message = "Số lượng phải lớn hơn 0")
    Integer quantity,

    @NotNull(message = "Tổng tiền không được để trống")
    @PositiveOrZero(message = "Tổng tiền không được âm")
    BigDecimal totalPrice,

    @Size(max = 255, message = "Phương thức thanh toán không được vượt quá 255 ký tự")
    String paymentMethod
) {}
