package com.goalguard.backend.payment;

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
    OrderDtos.Placed placeOrder(@RequestBody OrderDtos.PlaceRequest request) {
        return orders.placeOrder(request);
    }

    @GetMapping("/order-history/{userId}")
    List<OrderDtos.History> orderHistory(@PathVariable long userId) {
        return orders.history(userId);
    }

    @GetMapping("/user/{userId}")
    List<OrderDtos.ByOwner> ordersByOwner(@PathVariable long userId) {
        return orders.byOwner(userId);
    }

    @GetMapping("/{id}")
    ResponseEntity<?> orderById(@PathVariable long id) {
        return orders.find(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(new OrderDtos.Message("Order not found")));
    }

    @PutMapping("/{id}/update-status")
    ResponseEntity<OrderDtos.StatusResult> updateStatus(@PathVariable long id,
                                                        @RequestBody OrderDtos.StatusRequest request) {
        return switch (orders.updateStatus(id, request.status())) {
            case INVALID_STATUS -> ResponseEntity.badRequest().body(new OrderDtos.StatusResult(false));
            case UPDATED -> ResponseEntity.ok(new OrderDtos.StatusResult(true));
            case ORDER_NOT_FOUND -> ResponseEntity.ok(new OrderDtos.StatusResult(false));
        };
    }

    @ExceptionHandler(OrderService.OrderRejected.class)
    ResponseEntity<OrderDtos.Message> rejectedOrder(OrderService.OrderRejected exception) {
        return ResponseEntity.badRequest().body(new OrderDtos.Message(exception.getMessage()));
    }
}
