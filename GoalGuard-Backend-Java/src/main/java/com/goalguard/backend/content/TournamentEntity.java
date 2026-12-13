package com.goalguard.backend.content;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@Table(name = "tournaments")
@DynamicUpdate
class TournamentEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Integer id;
    String name;
    String info;
    Integer teams;
    Integer matches;
    @Column(name = "group_count")
    Integer groupCount;
    Integer prizes;
    String status;
    @Column(name = "approval_status")
    String approvalStatus;
    @Column(name = "id_users")
    Integer userId;
    String image;

    protected TournamentEntity() {}
}
