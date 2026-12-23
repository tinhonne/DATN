package com.goalguard.backend.projection.content;

public interface NamedTournamentResultProjection {
    Integer getId();
    Integer getTournamentId();
    String getResultInfo();
    String getImage();
    String getTournamentName();
}
