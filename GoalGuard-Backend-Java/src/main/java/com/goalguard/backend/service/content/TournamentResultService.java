package com.goalguard.backend.service.content;

import com.goalguard.backend.dto.request.content.CreateTournamentResultRequest;
import com.goalguard.backend.dto.request.content.UpdateTournamentResultRequest;
import com.goalguard.backend.dto.response.content.NamedTournamentResultResponse;
import com.goalguard.backend.dto.response.content.TournamentResultChangedResponse;
import com.goalguard.backend.dto.response.content.TournamentResultResponse;
import java.util.List;
import java.util.Optional;

public interface TournamentResultService {
    List<NamedTournamentResultResponse> all();

    List<TournamentResultResponse> search(String keyword);

    List<NamedTournamentResultResponse> byUser(String id);

    Optional<TournamentResultResponse> byTournament(String id);

    TournamentResultChangedResponse create(CreateTournamentResultRequest body);

    Optional<TournamentResultChangedResponse> update(String id, UpdateTournamentResultRequest body);

    void delete(String id);
}
