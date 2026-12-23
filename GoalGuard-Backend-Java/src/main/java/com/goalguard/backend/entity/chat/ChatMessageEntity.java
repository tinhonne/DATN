package com.goalguard.backend.entity.chat;

import com.goalguard.backend.base.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "chat_messages")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChatMessageEntity extends BaseEntity<Long> {
    @Column(name = "user_id")
    private Integer userId;
    @Column(name = "session_id")
    private String sessionId;
    @Column(name = "role")
    private String role;
    @Column(name = "content")
    private String content;
    @Column(name = "court_results")
    private String courtResults;
    @Column(name = "created_at")
    private Instant createdAt;

    public ChatMessageEntity(Integer userId, String sessionId, String role, String content, String courtResults) {
        this.userId = userId;
        this.sessionId = sessionId;
        this.role = role;
        this.content = content;
        this.courtResults = courtResults;
        this.createdAt = Instant.now();
    }
}
