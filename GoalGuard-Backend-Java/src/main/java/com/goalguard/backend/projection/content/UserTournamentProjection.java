package com.goalguard.backend.projection.content;

public interface UserTournamentProjection {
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
