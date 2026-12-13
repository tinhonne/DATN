package com.goalguard.backend.repository.order;

import com.goalguard.backend.entity.order.OrderEntity;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {
    String ORDER_COLUMNS = """
            o.id, o.user_id AS userId, o.court_id AS courtId, o.product_id AS productId,
            o.quantity, o.total_price AS totalPrice, o.payment_method AS paymentMethod,
            UNIX_TIMESTAMP(o.created_at) AS createdAtEpoch, o.status
            """;

    @Query(value = "SELECT price FROM products WHERE id = :productId", nativeQuery = true)
    Optional<BigDecimal> findProductPrice(@Param("productId") Long productId);

    @Query(value = "SELECT " + ORDER_COLUMNS + """
            , c.name AS courtName, p.name AS productName
            FROM orders o
            LEFT JOIN courts c ON o.court_id = c.id
            LEFT JOIN products p ON o.product_id = p.id
            WHERE o.user_id = :userId
            ORDER BY o.id DESC
            """, nativeQuery = true)
    List<HistoryRow> findHistory(@Param("userId") long userId);

    @Query(value = "SELECT " + ORDER_COLUMNS + """
            , u.username AS userName, u.phone, p.name AS productName
            FROM orders o
            JOIN courts c ON o.court_id = c.id
            JOIN users u ON o.user_id = u.id
            JOIN products p ON o.product_id = p.id
            WHERE c.id_users = :userId
            ORDER BY o.created_at DESC
            """, nativeQuery = true)
    List<OwnerRow> findByCourtOwner(@Param("userId") long userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "UPDATE orders SET status = :status WHERE id = :orderId", nativeQuery = true)
    int updateStatus(@Param("orderId") long orderId, @Param("status") String status);

    interface OrderRow {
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

    interface HistoryRow extends OrderRow {
        String getCourtName();

        String getProductName();
    }

    interface OwnerRow extends OrderRow {
        String getUserName();

        String getPhone();

        String getProductName();
    }
}
