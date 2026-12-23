package com.goalguard.backend.entity.booking;

import com.goalguard.backend.base.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "product_types")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductTypeEntity extends BaseEntity<Integer> {
    @Column(name = "name")
    private String name;

    @Column(name = "status")
    private String status;

    public ProductTypeEntity(String name, String status) {
        this.name = name;
        this.status = status;
    }
}
