package com.goalguard.backend.entity.booking;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "products")
public class ProductEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "name")
    private String name;

    @Column(name = "price")
    private BigDecimal price;

    @Column(name = "quantity")
    private Integer quantity;

    @Column(name = "status")
    private String status;

    @Column(name = "item_status")
    private String itemStatus;

    @Column(name = "id_product_type")
    private Integer productTypeId;

    @Column(name = "id_user")
    private Integer userId;

    @Column(name = "image")
    private String image;

    protected ProductEntity() {
    }

    public ProductEntity(String name, BigDecimal price, Integer quantity, String status,
        String itemStatus, Integer productTypeId, Integer userId, String image) {
        this.name = name;
        this.price = price;
        this.quantity = quantity;
        this.status = status;
        this.itemStatus = itemStatus;
        this.productTypeId = productTypeId;
        this.userId = userId;
        this.image = image;
    }

    public Integer id() {
        return id;
    }
}
