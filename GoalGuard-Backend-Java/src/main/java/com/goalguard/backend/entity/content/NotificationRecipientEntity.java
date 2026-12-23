package com.goalguard.backend.entity.content;

import com.goalguard.backend.base.entity.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "notification_recipients")
@Getter
@NoArgsConstructor
public class NotificationRecipientEntity extends BaseEntity<Long> {
    private Integer notificationId;
    private Long userId;
    private LocalDateTime readAt;
    private LocalDateTime createdAt;
}
