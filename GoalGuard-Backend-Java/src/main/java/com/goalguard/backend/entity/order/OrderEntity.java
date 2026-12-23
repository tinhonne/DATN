package com.goalguard.backend.entity.order;

import com.goalguard.backend.base.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.sql.Timestamp;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Generated;

@Entity
@Table(name = "orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderEntity extends BaseEntity<Long> {
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "court_id")
    private Long courtId;

    @Column(name = "product_id")
    private Long productId;

    @Column(name = "quantity")
    private Integer quantity;

    @Column(name = "total_price")
    private BigDecimal totalPrice;

    @Column(name = "payment_method")
    private String paymentMethod;

    @Generated
    @Column(name = "created_at", insertable = false, updatable = false)
    private Timestamp createdAt;

    @Generated
    @Column(name = "status", insertable = false)
    private String status;

    public OrderEntity(Long userId, Long courtId, Long productId, Integer quantity,
                BigDecimal totalPrice, String paymentMethod) {
        this.userId = userId;
        this.courtId = courtId;
        this.productId = productId;
        this.quantity = quantity;
        this.totalPrice = totalPrice;
        this.paymentMethod = paymentMethod;
    }
}
