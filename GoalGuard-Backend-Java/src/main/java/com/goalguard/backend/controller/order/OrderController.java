package com.goalguard.backend.controller.order;

import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.OrderError;
import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.dto.request.order.PlaceOrderRequest;
import com.goalguard.backend.dto.request.order.UpdateOrderStatusRequest;
import com.goalguard.backend.dto.response.order.OrderResponses;
import com.goalguard.backend.service.order.OrderService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class OrderController {
    private final OrderService orders;

    OrderController(OrderService orders) {
        this.orders = orders;
    }

    @PostMapping(ApiRoutes.ORDER_PLACE_ORDER)
    OrderResponses.Placed placeOrder(@Valid @RequestBody PlaceOrderRequest request) {
        return orders.placeOrder(request);
    }

    @GetMapping(ApiRoutes.ORDER_ORDER_HISTORY)
    List<OrderResponses.History> orderHistory(@PathVariable long userId) {
        return orders.history(userId);
    }

    @GetMapping(ApiRoutes.ORDER_ORDERS_BY_OWNER)
    List<OrderResponses.ByOwner> ordersByOwner(@PathVariable long userId) {
        return orders.byOwner(userId);
    }

    @GetMapping(ApiRoutes.ORDER_ORDER_BY_ID)
    ResponseEntity<?> orderById(@PathVariable long id) {
        return orders.find(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseThrow(() -> new AppException(OrderError.ORDER_NOT_FOUND));
    }

    @PutMapping(ApiRoutes.ORDER_UPDATE_STATUS)
    ResponseEntity<OrderResponses.StatusResult> updateStatus(@PathVariable long id,
                                                        @Valid @RequestBody UpdateOrderStatusRequest request) {
        return switch (orders.updateStatus(id, request.status())) {
            case INVALID_STATUS -> throw new AppException(OrderError.INVALID_ORDER_STATUS);
            case UPDATED -> ResponseEntity.ok(new OrderResponses.StatusResult(true));
            case ORDER_NOT_FOUND -> throw new AppException(OrderError.ORDER_NOT_FOUND);
        };
    }
}
