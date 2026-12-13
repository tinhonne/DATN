package com.goalguard.backend.service.content;

import com.goalguard.backend.dto.request.content.CreateTournamentRequest;
import com.goalguard.backend.dto.request.content.UpdateTournamentRequest;
import com.goalguard.backend.dto.response.content.TournamentChangedResponse;
import com.goalguard.backend.dto.response.content.TournamentResponse;
import com.goalguard.backend.dto.response.content.UserTournamentResponse;
import java.util.List;
import java.util.Optional;

public interface TournamentService {
    List<TournamentResponse> all();

    List<TournamentResponse> search(String keyword);

    List<UserTournamentResponse> byUser(String id);

    Optional<TournamentResponse> byId(String id);

    TournamentChangedResponse create(CreateTournamentRequest body);

    Optional<TournamentChangedResponse> update(String id, UpdateTournamentRequest body);

    boolean approve(String id, String approvalStatus);

    void delete(String id);
}
