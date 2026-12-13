package com.goalguard.backend.entity.order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.sql.Timestamp;
import org.hibernate.annotations.Generated;

@Entity
@Table(name = "orders")
public class OrderEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "court_id")
    private Long courtId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "total_price", nullable = false)
    private BigDecimal totalPrice;

    @Column(name = "payment_method")
    private String paymentMethod;

    @Generated
    @Column(name = "created_at", insertable = false, updatable = false)
    private Timestamp createdAt;

    @Generated
    @Column(name = "status", insertable = false)
    private String status;

    protected OrderEntity() {}

    public OrderEntity(Long userId, Long courtId, Long productId, Integer quantity,
                BigDecimal totalPrice, String paymentMethod) {
        this.userId = userId;
        this.courtId = courtId;
        this.productId = productId;
        this.quantity = quantity;
        this.totalPrice = totalPrice;
        this.paymentMethod = paymentMethod;
    }

    public Long id() {
        return id;
    }

    public Long userId() {
        return userId;
    }

    public Long courtId() {
        return courtId;
    }

    public Long productId() {
        return productId;
    }

    public Integer quantity() {
        return quantity;
    }

    public BigDecimal totalPrice() {
        return totalPrice;
    }

    public String paymentMethod() {
        return paymentMethod;
    }

    public Timestamp createdAt() {
        return createdAt;
    }

    public String status() {
        return status;
    }
}
