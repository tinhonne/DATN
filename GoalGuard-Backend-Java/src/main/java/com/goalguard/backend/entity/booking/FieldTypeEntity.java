package com.goalguard.backend.entity.booking;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "field_types")
public class FieldTypeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "type")
    private String type;

    @Column(name = "status")
    private String status;

    protected FieldTypeEntity() {
    }

    public FieldTypeEntity(String type, String status) {
        this.type = type;
        this.status = status;
    }

    public Integer id() {
        return id;
    }
}
