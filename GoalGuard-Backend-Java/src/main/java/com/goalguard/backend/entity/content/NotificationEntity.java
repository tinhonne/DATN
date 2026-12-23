package com.goalguard.backend.entity.content;

import com.goalguard.backend.base.entity.BaseAuditedEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "notifications")
@Getter
@NoArgsConstructor
public class NotificationEntity extends BaseAuditedEntity<Integer> {
    @Setter
    private String title;
    @Setter
    private String content;
    @Setter
    private String role;
    private String type;
    @Setter
    private String customTypeName;

    private String summary;
    private String referenceType;
    private Long referenceId;
    private Long createdBy;
    private String eventKey;

    public NotificationEntity(String type, String title, String content, String role,
                              String referenceType, Long referenceId, Long createdBy, String eventKey) {
        this.type = type;
        this.title = title;
        this.content = content;
        this.summary = content.substring(0, content.offsetByCodePoints(0, Math.min(120, content.codePointCount(0, content.length()))));
        this.role = role;
        this.referenceType = referenceType;
        this.referenceId = referenceId;
        this.createdBy = createdBy;
        this.eventKey = eventKey;
    }
}
