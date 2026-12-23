package com.goalguard.backend.service.order;

import com.goalguard.backend.projection.order.OrderProjection;
import lombok.RequiredArgsConstructor;
import com.goalguard.backend.service.content.NotificationService;
import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.CommonError;
import com.goalguard.backend.exception.error.OrderError;
import com.goalguard.backend.exception.error.BookingError;
import com.goalguard.backend.dto.request.order.PlaceOrderRequest;
import com.goalguard.backend.dto.response.order.OrderResponses;
import com.goalguard.backend.entity.order.OrderEntity;
import com.goalguard.backend.repository.order.OrderRepository;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {
    private static final Set<String> STATUSES = Set.of("pending", "approved", "final", "rejected");

    private final NotificationService notices;
    private final OrderRepository orders;

    @Override
    @Transactional
    public OrderResponses.Placed placeOrder(PlaceOrderRequest request) {
        if (!positive(request.userId()) || !positive(request.courtId()) || !positive(request.productId())
                || request.quantity() == null || request.quantity() <= 0) {
            throw new AppException(CommonError.INVALID_INPUT);
        }

        BigDecimal unitPrice = orders.findProductPrice(request.productId())
                .orElseThrow(() -> new AppException(BookingError.PRODUCT_NOT_FOUND));
        BigDecimal total = unitPrice.multiply(BigDecimal.valueOf(request.quantity()));
        if (request.totalPrice() == null || total.compareTo(request.totalPrice()) != 0) {
            throw new AppException(OrderError.PRICE_CHANGED);
        }

        OrderEntity order = orders.save(new OrderEntity(request.userId(), request.courtId(), request.productId(),
                request.quantity(), total, request.paymentMethod()));
        notices.order(order.getId(), "created");
        return new OrderResponses.Placed("Đặt dịch vụ thành công", order.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponses.History> history(long userId) {
        return orders.findHistory(userId).stream()
                .map(row -> new OrderResponses.History(detail(row), row.getCourtName(), row.getProductName()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponses.ByOwner> byOwner(long userId) {
        return orders.findByCourtOwner(userId).stream()
                .map(row -> new OrderResponses.ByOwner(detail(row), row.getUserName(), row.getPhone(), row.getProductName()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OrderResponses.Detail> find(long orderId) {
        return orders.findById(orderId).map(OrderServiceImpl::detail);
    }

    @Override
    @Transactional
    public UpdateResult updateStatus(long orderId, String status) {
        if (status == null || !STATUSES.contains(status)) {
            return UpdateResult.INVALID_STATUS;
        }
        notices.order(orderId, status);
        return orders.updateStatus(orderId, status) == 1
                ? UpdateResult.UPDATED
                : UpdateResult.ORDER_NOT_FOUND;
    }

    private static OrderResponses.Detail detail(OrderEntity order) {
        BigDecimal total = order.getTotalPrice();
        Timestamp createdAt = order.getCreatedAt();
        return new OrderResponses.Detail(order.getId(), order.getUserId(), order.getCourtId(), order.getProductId(),
                order.getQuantity(), total == null ? null : total.toPlainString(), order.getPaymentMethod(),
                createdAt == null ? null : createdAt.toInstant().toString(), order.getStatus());
    }

    private static OrderResponses.Detail detail(OrderProjection row) {
        BigDecimal total = row.getTotalPrice();
        Long createdAt = row.getCreatedAtEpoch();
        return new OrderResponses.Detail(row.getId(), row.getUserId(), row.getCourtId(), row.getProductId(),
                row.getQuantity(), total == null ? null : total.toPlainString(), row.getPaymentMethod(),
                createdAt == null ? null : Instant.ofEpochSecond(createdAt).toString(), row.getStatus());
    }

    private static boolean positive(Long value) {
        return value != null && value > 0;
    }
}
