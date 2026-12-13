package com.goalguard.backend.repository.auth;

import com.goalguard.backend.entity.auth.EmployeeEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface EmployeeRepository extends JpaRepository<EmployeeEntity, Long> {
    List<EmployeeEntity> findByUserId(long userId);

    @Modifying
    @Transactional
    @Query("""
        UPDATE EmployeeEntity e SET e.username = :username, e.email = :email, e.role = :role,
            e.status = :status, e.employeeCode = :employeeCode WHERE e.id = :id
        """)
    int replace(@Param("id") long id, @Param("username") String username, @Param("email") String email,
                @Param("role") String role, @Param("status") String status, @Param("employeeCode") String employeeCode);

    @Modifying
    @Transactional
    @Query("DELETE FROM EmployeeEntity e WHERE e.id = :id")
    int deleteEmployee(@Param("id") long id);
}
