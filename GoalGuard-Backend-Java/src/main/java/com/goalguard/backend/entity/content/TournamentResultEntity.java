package com.goalguard.backend.entity.content;

import com.goalguard.backend.base.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@Table(name = "tournament_results")
@DynamicUpdate
@Getter
@Setter
@NoArgsConstructor
public class TournamentResultEntity extends BaseEntity<Integer> {
    @Column(name = "tournament_id")
    private Integer tournamentId;
    @Column(name = "result_info")
    private String resultInfo;
    private String image;
}
