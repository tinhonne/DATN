package com.goalguard.backend.content;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface NotificationRepository extends JpaRepository<NotificationEntity, Integer> {
    List<NotificationEntity> findByRole(String role);

    @Query(value = "SELECT email FROM users WHERE role = :role", nativeQuery = true)
    List<String> findRecipientEmails(@Param("role") String role);
}
