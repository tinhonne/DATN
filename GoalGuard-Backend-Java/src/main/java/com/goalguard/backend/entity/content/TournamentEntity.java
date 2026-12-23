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
@Table(name = "tournaments")
@DynamicUpdate
@Getter
@Setter
@NoArgsConstructor
public class TournamentEntity extends BaseEntity<Integer> {
    private String name;
    private String info;
    private Integer teams;
    private Integer matches;
    @Column(name = "group_count")
    private Integer groupCount;
    private Integer prizes;
    private String status;
    @Column(name = "approval_status")
    private String approvalStatus;
    @Column(name = "id_users")
    private Integer userId;
    private String image;
}
