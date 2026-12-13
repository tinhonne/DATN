package com.goalguard.backend.service.order;

import com.goalguard.backend.dto.request.order.PlaceOrderRequest;
import com.goalguard.backend.dto.response.order.OrderResponses;
import java.util.List;
import java.util.Optional;

public interface OrderService {
    OrderResponses.Placed placeOrder(PlaceOrderRequest request);

    List<OrderResponses.History> history(long userId);

    List<OrderResponses.ByOwner> byOwner(long userId);

    Optional<OrderResponses.Detail> find(long orderId);

    UpdateResult updateStatus(long orderId, String status);

    enum UpdateResult {
        INVALID_STATUS,
        UPDATED,
        ORDER_NOT_FOUND
    }
}
