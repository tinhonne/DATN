package com.goalguard.backend.repository.chat;

import com.goalguard.backend.entity.chat.ChatMessageEntity;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ChatMessageRepository extends JpaRepository<ChatMessageEntity, Long> {
    List<ChatMessageEntity> findByUserIdAndSessionIdOrderByIdDesc(Integer userId, String sessionId, Pageable pageable);
    @Modifying
    @Query("DELETE FROM ChatMessageEntity m WHERE ((:userId IS NULL AND m.userId IS NULL) OR m.userId = :userId) AND m.sessionId = :sessionId")
    void clearSession(@Param("userId") Integer userId, @Param("sessionId") String sessionId);
    @Modifying
    @Query("DELETE FROM ChatMessageEntity m WHERE ((:userId IS NULL AND m.userId IS NULL) OR m.userId = :userId) AND m.sessionId = :sessionId AND m.id < :id")
    void trimSession(@Param("userId") Integer userId, @Param("sessionId") String sessionId, @Param("id") Long id);
    @Modifying
    @Query("DELETE FROM ChatMessageEntity m WHERE m.createdAt < :cutoff")
    int deleteExpired(@Param("cutoff") Instant cutoff);
    @Query(value = "SELECT COUNT(DISTINCT COALESCE(user_id,0), session_id) FROM chat_messages", nativeQuery = true)
    long countConversations();
}
