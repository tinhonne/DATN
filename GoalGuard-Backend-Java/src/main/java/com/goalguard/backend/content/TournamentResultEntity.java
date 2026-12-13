package com.goalguard.backend.content;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@Table(name = "tournament_results")
@DynamicUpdate
class TournamentResultEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Integer id;
    @Column(name = "tournament_id")
    Integer tournamentId;
    @Column(name = "result_info")
    String resultInfo;
    String image;

    protected TournamentResultEntity() {}
}
