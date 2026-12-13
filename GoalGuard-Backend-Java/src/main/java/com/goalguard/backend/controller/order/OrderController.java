package com.goalguard.backend.controller.order;

import com.goalguard.backend.dto.request.order.PlaceOrderRequest;
import com.goalguard.backend.dto.request.order.UpdateOrderStatusRequest;
import com.goalguard.backend.dto.response.order.OrderResponses;
import com.goalguard.backend.service.order.OrderRejectedException;
import com.goalguard.backend.service.order.OrderService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
class OrderController {
    private final OrderService orders;

    OrderController(OrderService orders) {
        this.orders = orders;
    }

    @PostMapping("/place-order")
    OrderResponses.Placed placeOrder(@Valid @RequestBody PlaceOrderRequest request) {
        return orders.placeOrder(request);
    }

    @GetMapping("/order-history/{userId}")
    List<OrderResponses.History> orderHistory(@PathVariable long userId) {
        return orders.history(userId);
    }

    @GetMapping("/user/{userId}")
    List<OrderResponses.ByOwner> ordersByOwner(@PathVariable long userId) {
        return orders.byOwner(userId);
    }

    @GetMapping("/{id}")
    ResponseEntity<?> orderById(@PathVariable long id) {
        return orders.find(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new OrderResponses.Message("Order not found")));
    }

    @PutMapping("/{id}/update-status")
    ResponseEntity<OrderResponses.StatusResult> updateStatus(@PathVariable long id,
                                                        @Valid @RequestBody UpdateOrderStatusRequest request) {
        return switch (orders.updateStatus(id, request.status())) {
            case INVALID_STATUS -> ResponseEntity.badRequest().body(new OrderResponses.StatusResult(false));
            case UPDATED -> ResponseEntity.ok(new OrderResponses.StatusResult(true));
            case ORDER_NOT_FOUND -> ResponseEntity.ok(new OrderResponses.StatusResult(false));
        };
    }

    @ExceptionHandler(OrderRejectedException.class)
    ResponseEntity<OrderResponses.Message> rejectedOrder(OrderRejectedException exception) {
        return ResponseEntity.badRequest().body(new OrderResponses.Message(exception.getMessage()));
    }
}
