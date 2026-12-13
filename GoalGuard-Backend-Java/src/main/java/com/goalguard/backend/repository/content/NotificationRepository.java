package com.goalguard.backend.repository.content;

import com.goalguard.backend.entity.content.NotificationEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<NotificationEntity, Integer> {
    List<NotificationEntity> findByRole(String role);

    @Query(value = "SELECT email FROM users WHERE role = :role", nativeQuery = true)
    List<String> findRecipientEmails(@Param("role") String role);
}
