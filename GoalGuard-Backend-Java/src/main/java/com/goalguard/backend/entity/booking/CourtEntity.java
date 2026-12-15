package com.goalguard.backend.entity.booking;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "courts")
public class CourtEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "name")
    private String name;

    @Column(name = "id_areas")
    private Integer areaId;

    @Column(name = "id_field_types")
    private Integer fieldTypeId;

    @Column(name = "id_users")
    private Integer userId;

    @Column(name = "approval_status", insertable = false, updatable = false)
    private String approvalStatus;

    @Column(name = "deleted_at", insertable = false, updatable = false)
    private LocalDateTime deletedAt;

    public boolean isDeleted() {
        return deletedAt != null;
    }

    @Column(name = "status")
    private String status;

    @Column(name = "price")
    private BigDecimal price;

    @Column(name = "image")
    private String image;

    @Column(name = "description")
    private String description;

    protected CourtEntity() {
    }

    public CourtEntity(String name, Integer areaId, Integer fieldTypeId, Integer userId,
        String status, BigDecimal price, String image, String description) {
        this.name = name;
        this.areaId = areaId;
        this.fieldTypeId = fieldTypeId;
        this.userId = userId;
        this.status = status;
        this.price = price;
        this.image = image;
        this.description = description;
    }

    public Integer id() {
        return id;
    }

    public BigDecimal price() {
        return price;
    }
}
