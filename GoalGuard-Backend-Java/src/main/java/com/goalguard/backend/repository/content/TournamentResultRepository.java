package com.goalguard.backend.repository.content;

import com.goalguard.backend.entity.content.TournamentResultEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TournamentResultRepository extends JpaRepository<TournamentResultEntity, Integer> {
    String NAMED_RESULTS = """
        SELECT tr.id, tr.tournament_id AS tournamentId, tr.result_info AS resultInfo, tr.image,
               t.name AS tournamentName
        FROM tournament_results tr JOIN tournaments t ON tr.tournament_id = t.id
        """;

    @Query(value = NAMED_RESULTS, nativeQuery = true)
    List<NamedResult> findNamedResults();

    @Query(value = NAMED_RESULTS + "WHERE t.id_users = :userId", nativeQuery = true)
    List<NamedResult> findNamedResultsByUser(@Param("userId") String userId);

    @Query("select r from TournamentResultEntity r where r.resultInfo like :term")
    List<TournamentResultEntity> search(@Param("term") String term);

    @Query(value = "SELECT * FROM tournament_results WHERE tournament_id = :id LIMIT 1", nativeQuery = true)
    Optional<TournamentResultEntity> findFirstByLegacyTournamentId(@Param("id") String id);

    @Query(value = "SELECT * FROM tournament_results WHERE id = :id", nativeQuery = true)
    Optional<TournamentResultEntity> findByLegacyId(@Param("id") String id);

    @Modifying
    @Query(value = "DELETE FROM tournament_results WHERE id = :id", nativeQuery = true)
    void deleteByLegacyId(@Param("id") String id);

    interface NamedResult {
        Integer getId();
        Integer getTournamentId();
        String getResultInfo();
        String getImage();
        String getTournamentName();
    }
}
