package com.goalguard.backend.repository.content;

import com.goalguard.backend.entity.content.NotificationEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<NotificationEntity, Integer> {
    @Query(value = "SELECT * FROM notifications WHERE FIND_IN_SET(:role,role)>0 ORDER BY id DESC", nativeQuery = true)
    List<NotificationEntity> findByRoleOrderByIdDesc(@Param("role") String role);
    List<NotificationEntity> findAllByCreatedByIsNotNullOrReferenceTypeIsNullOrderByIdDesc();
    boolean existsByEventKey(String key);
}
