package com.goalguard.backend.controller.order;

import com.goalguard.backend.base.response.BaseResponse;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.OrderError;
import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.dto.request.order.PlaceOrderRequest;
import com.goalguard.backend.dto.request.order.UpdateOrderStatusRequest;
import com.goalguard.backend.dto.response.order.OrderResponses;
import com.goalguard.backend.service.order.OrderService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
class OrderController {
    private final OrderService orders;

    @PostMapping(ApiRoutes.ORDER_PLACE_ORDER)
    BaseResponse<OrderResponses.Placed> placeOrder(@Valid @RequestBody PlaceOrderRequest request) {
        var result = orders.placeOrder(request);
        return BaseResponse.success(result.message(), result);
    }

    @GetMapping(ApiRoutes.ORDER_ORDER_HISTORY)
    BaseResponse<List<OrderResponses.History>> orderHistory(@PathVariable long userId) {
        return BaseResponse.success(orders.history(userId));
    }

    @GetMapping(ApiRoutes.ORDER_ORDERS_BY_OWNER)
    BaseResponse<List<OrderResponses.ByOwner>> ordersByOwner(@PathVariable long userId) {
        return BaseResponse.success(orders.byOwner(userId));
    }

    @GetMapping(ApiRoutes.ORDER_ORDER_BY_ID)
    BaseResponse<OrderResponses.Detail> orderById(@PathVariable long id) {
        return orders.find(id)
                .map(BaseResponse::success)
                .orElseThrow(() -> new AppException(OrderError.ORDER_NOT_FOUND));
    }

    @PutMapping(ApiRoutes.ORDER_UPDATE_STATUS)
    BaseResponse<OrderResponses.StatusResult> updateStatus(@PathVariable long id,
                                                        @Valid @RequestBody UpdateOrderStatusRequest request) {
        return switch (orders.updateStatus(id, request.status())) {
            case INVALID_STATUS -> throw new AppException(OrderError.INVALID_ORDER_STATUS);
            case UPDATED -> BaseResponse.success(new OrderResponses.StatusResult(true));
            case ORDER_NOT_FOUND -> throw new AppException(OrderError.ORDER_NOT_FOUND);
        };
    }
}
