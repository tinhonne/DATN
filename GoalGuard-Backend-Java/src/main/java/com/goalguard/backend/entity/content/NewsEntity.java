package com.goalguard.backend.entity.content;

import com.goalguard.backend.base.entity.BaseAuditedEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@Table(name = "news")
@DynamicUpdate
@Getter
@Setter
@NoArgsConstructor
public class NewsEntity extends BaseAuditedEntity<Integer> {
    private String name;
    private String description;
    private String image;
}
