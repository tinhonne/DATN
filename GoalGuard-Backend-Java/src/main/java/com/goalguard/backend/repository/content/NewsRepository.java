package com.goalguard.backend.repository.content;

import com.goalguard.backend.entity.content.NewsEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NewsRepository extends JpaRepository<NewsEntity, Integer> {
    @Query("select n from NewsEntity n where n.name like :term or n.description like :term")
    List<NewsEntity> search(@Param("term") String term);

    @Query(value = "SELECT * FROM news WHERE id = :id", nativeQuery = true)
    Optional<NewsEntity> findByLegacyId(@Param("id") String id);

    @Modifying
    @Query(value = "DELETE FROM news WHERE id = :id", nativeQuery = true)
    void deleteByLegacyId(@Param("id") String id);
}
