package com.goalguard.backend.repository.content;

import com.goalguard.backend.entity.content.TournamentEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TournamentRepository extends JpaRepository<TournamentEntity, Integer> {
    @Query("select t from TournamentEntity t where t.name like :term")
    List<TournamentEntity> search(@Param("term") String term);

    @Query(value = """
        SELECT t.id, t.name, t.info, t.teams, t.matches, t.group_count AS groupCount, t.prizes,
               t.status, t.approval_status AS approvalStatus, t.id_users AS userId, t.image,
               u.username AS userName
        FROM tournaments t JOIN users u ON t.id_users = u.id
        WHERE t.id_users = :userId
        """, nativeQuery = true)
    List<UserTournamentRow> findByUser(@Param("userId") String userId);

    @Query(value = "SELECT * FROM tournaments WHERE id = :id", nativeQuery = true)
    Optional<TournamentEntity> findByLegacyId(@Param("id") String id);

    @Modifying
    @Query(value = "DELETE FROM tournaments WHERE id = :id", nativeQuery = true)
    void deleteByLegacyId(@Param("id") String id);

    interface UserTournamentRow {
        Integer getId();
        String getName();
        String getInfo();
        Integer getTeams();
        Integer getMatches();
        Integer getGroupCount();
        Integer getPrizes();
        String getStatus();
        String getApprovalStatus();
        Integer getUserId();
        String getImage();
        String getUserName();
    }
}
