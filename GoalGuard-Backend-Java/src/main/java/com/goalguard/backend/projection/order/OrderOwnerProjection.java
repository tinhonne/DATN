package com.goalguard.backend.projection.order;

public interface OrderOwnerProjection extends OrderProjection {
    String getUserName();

    String getPhone();

    String getProductName();
}
