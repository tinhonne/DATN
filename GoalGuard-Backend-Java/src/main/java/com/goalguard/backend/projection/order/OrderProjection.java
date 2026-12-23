package com.goalguard.backend.projection.order;

import java.math.BigDecimal;

public interface OrderProjection {
    Long getId();

    Long getUserId();

    Long getCourtId();

    Long getProductId();

    Integer getQuantity();

    BigDecimal getTotalPrice();

    String getPaymentMethod();

    Long getCreatedAtEpoch();

    String getStatus();
}
