package com.goalguard.backend.payment;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class OrderService {
    private static final Set<String> STATUSES = Set.of("pending", "approved", "final", "rejected");

    private final OrderRepository orders;

    OrderService(OrderRepository orders) {
        this.orders = orders;
    }

    @Transactional
    public OrderDtos.Placed placeOrder(OrderDtos.PlaceRequest request) {
        if (!positive(request.userId()) || !positive(request.courtId()) || !positive(request.productId())
                || request.quantity() == null || request.quantity() <= 0) {
            throw new OrderRejected("Thiếu dữ liệu");
        }

        BigDecimal unitPrice = orders.findProductPrice(request.productId())
                .orElseThrow(() -> new OrderRejected("Sản phẩm không tồn tại"));
        BigDecimal total = unitPrice.multiply(BigDecimal.valueOf(request.quantity()));
        if (request.totalPrice() == null || total.compareTo(request.totalPrice()) != 0) {
            throw new OrderRejected("Giá sản phẩm đã thay đổi");
        }

        OrderEntity order = orders.save(new OrderEntity(request.userId(), request.courtId(), request.productId(),
                request.quantity(), total, request.paymentMethod()));
        return new OrderDtos.Placed("Đặt dịch vụ thành công", order.id());
    }

    @Transactional(readOnly = true)
    public List<OrderDtos.History> history(long userId) {
        return orders.findHistory(userId).stream()
                .map(row -> new OrderDtos.History(detail(row), row.getCourtName(), row.getProductName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OrderDtos.ByOwner> byOwner(long userId) {
        return orders.findByCourtOwner(userId).stream()
                .map(row -> new OrderDtos.ByOwner(detail(row), row.getUserName(), row.getPhone(), row.getProductName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<OrderDtos.Detail> find(long orderId) {
        return orders.findById(orderId).map(OrderService::detail);
    }

    @Transactional
    public UpdateResult updateStatus(long orderId, String status) {
        if (status == null || !STATUSES.contains(status)) {
            return UpdateResult.INVALID_STATUS;
        }
        return orders.updateStatus(orderId, status) == 1
                ? UpdateResult.UPDATED
                : UpdateResult.ORDER_NOT_FOUND;
    }

    private static OrderDtos.Detail detail(OrderEntity order) {
        BigDecimal total = order.totalPrice();
        Timestamp createdAt = order.createdAt();
        return new OrderDtos.Detail(order.id(), order.userId(), order.courtId(), order.productId(),
                order.quantity(), total == null ? null : total.toPlainString(), order.paymentMethod(),
                createdAt == null ? null : createdAt.toInstant().toString(), order.status());
    }

    private static OrderDtos.Detail detail(OrderRepository.OrderRow row) {
        BigDecimal total = row.getTotalPrice();
        Long createdAt = row.getCreatedAtEpoch();
        return new OrderDtos.Detail(row.getId(), row.getUserId(), row.getCourtId(), row.getProductId(),
                row.getQuantity(), total == null ? null : total.toPlainString(), row.getPaymentMethod(),
                createdAt == null ? null : Instant.ofEpochSecond(createdAt).toString(), row.getStatus());
    }

    private static boolean positive(Long value) {
        return value != null && value > 0;
    }

    enum UpdateResult {
        INVALID_STATUS,
        UPDATED,
        ORDER_NOT_FOUND
    }

    static class OrderRejected extends RuntimeException {
        OrderRejected(String message) {
            super(message);
        }
    }
}
