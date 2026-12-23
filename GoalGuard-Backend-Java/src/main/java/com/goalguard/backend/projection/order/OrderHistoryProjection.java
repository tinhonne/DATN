package com.goalguard.backend.projection.order;

public interface OrderHistoryProjection extends OrderProjection {
    String getCourtName();

    String getProductName();
}
