package com.goalguard.backend.repository.auth;

import com.goalguard.backend.entity.auth.UserEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findFirstByEmail(String email);

    @Query("""
        SELECT u.role FROM UserEntity u
        WHERE u.id = :id AND LOWER(COALESCE(u.status, '')) <> 'noactive'
        """)
    Optional<String> findEnabledAccountRole(@Param("id") long id);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    boolean existsByEmailAndIdNot(String email, long id);

    @Query(value = "SELECT * FROM users LIMIT :offset, :limit", nativeQuery = true)
    List<UserEntity> page(@Param("offset") long offset, @Param("limit") int limit);

    @Query("SELECT u FROM UserEntity u WHERE u.email LIKE :pattern")
    List<UserEntity> searchEmail(@Param("pattern") String pattern);

    @Query("SELECT u.email FROM UserEntity u WHERE u.role = :role")
    List<String> findEmailByRole(@Param("role") String role);

    @Modifying
    @Transactional
    @Query(value = "INSERT INTO notifications (title, content) VALUES (:title, :content)", nativeQuery = true)
    int insertNotification(@Param("title") String title, @Param("content") String content);

    @Modifying
    @Transactional
    @Query("""
        UPDATE UserEntity u SET u.username = :username, u.email = :email,
            u.password = COALESCE(:password, u.password), u.role = :role, u.phone = :phone,
            u.status = :status, u.imageQr = :imageQr, u.age = :age, u.gender = :gender
        WHERE u.id = :id
        """)
    int replace(@Param("id") long id, @Param("username") String username, @Param("email") String email,
                @Param("password") String password, @Param("role") String role, @Param("phone") String phone,
                @Param("status") String status, @Param("imageQr") String imageQr, @Param("age") Integer age,
                @Param("gender") String gender);

    @Modifying
    @Transactional
    @Query("""
        UPDATE UserEntity u SET u.username = COALESCE(:username, u.username),
            u.email = COALESCE(:email, u.email), u.phone = COALESCE(:phone, u.phone),
            u.status = COALESCE(:status, u.status), u.imageQr = COALESCE(:imageQr, u.imageQr),
            u.image = COALESCE(:image, u.image), u.role = COALESCE(:role, u.role),
            u.age = CASE WHEN :hasAge = true THEN :age ELSE u.age END,
            u.gender = COALESCE(:gender, u.gender)
        WHERE u.id = :id
        """)
    int changeProfile(@Param("id") long id, @Param("username") String username, @Param("email") String email,
                      @Param("phone") String phone, @Param("status") String status, @Param("imageQr") String imageQr,
                      @Param("image") String image, @Param("role") String role, @Param("hasAge") boolean hasAge,
                      @Param("age") Integer age, @Param("gender") String gender);

    @Modifying
    @Transactional
    @Query("UPDATE UserEntity u SET u.password = :password WHERE u.id = :id AND u.password = :currentPassword")
    int changePassword(@Param("id") long id, @Param("currentPassword") String currentPassword,
                       @Param("password") String password);

    @Modifying
    @Transactional
    @Query("UPDATE UserEntity u SET u.password = :password WHERE u.id = :id")
    int resetPassword(@Param("id") long id, @Param("password") String password);

    @Modifying
    @Transactional
    @Query("DELETE FROM UserEntity u WHERE u.id = :id")
    int deleteUser(@Param("id") long id);
}
