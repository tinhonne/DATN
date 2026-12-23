package com.goalguard.backend.entity.booking;

import com.goalguard.backend.base.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "field_types")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FieldTypeEntity extends BaseEntity<Integer> {
    @Column(name = "type")
    private String type;

    @Column(name = "status")
    private String status;

    public FieldTypeEntity(String type, String status) {
        this.type = type;
        this.status = status;
    }
}
