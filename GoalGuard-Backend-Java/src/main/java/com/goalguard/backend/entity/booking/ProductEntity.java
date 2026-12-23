package com.goalguard.backend.entity.booking;

import com.goalguard.backend.base.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "products")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductEntity extends BaseEntity<Integer> {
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
}
