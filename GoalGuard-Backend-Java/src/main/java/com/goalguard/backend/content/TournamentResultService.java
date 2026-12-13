package com.goalguard.backend.content;

import static com.goalguard.backend.content.ContentRequestValues.integer;
import static com.goalguard.backend.content.ContentRequestValues.text;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class TournamentResultService {
    private final TournamentResultRepository results;

    TournamentResultService(TournamentResultRepository results) {
        this.results = results;
    }

    List<TournamentResultDto.NamedResponse> all() {
        return results.findNamedResults().stream().map(TournamentResultDto.NamedResponse::from).toList();
    }

    List<TournamentResultDto.Response> search(String keyword) {
        return results.search("%" + keyword + "%").stream().map(TournamentResultDto.Response::from).toList();
    }

    List<TournamentResultDto.NamedResponse> byUser(String id) {
        return results.findNamedResultsByUser(id).stream().map(TournamentResultDto.NamedResponse::from).toList();
    }

    Optional<TournamentResultDto.Response> byTournament(String id) {
        return results.findFirstByLegacyTournamentId(id).map(TournamentResultDto.Response::from);
    }

    TournamentResultDto.Changed create(TournamentResultDto.Request body) {
        var result = new TournamentResultEntity();
        result.tournamentId = integer(body.value("tournament_id"));
        result.resultInfo = text(body.value("result_info"));
        result.image = text(body.value("image"));
        Integer id = results.save(result).id;
        return body.response(JsonNodeFactory.instance.numberNode(id));
    }

    @Transactional
    Optional<TournamentResultDto.Changed> update(String id, TournamentResultDto.Request body) {
        if (!body.hasUpdates()) {
            return Optional.empty();
        }
        results.findByLegacyId(id).ifPresent(result -> {
            if (body.fields().has("tournament_id")) {
                result.tournamentId = integer(body.value("tournament_id"));
            }
            if (body.fields().has("result_info")) {
                result.resultInfo = text(body.value("result_info"));
            }
            if (body.fields().has("image")) {
                result.image = text(body.value("image"));
            }
        });
        return Optional.of(body.response(JsonNodeFactory.instance.textNode(id)));
    }

    @Transactional
    void delete(String id) {
        results.deleteByLegacyId(id);
    }
}
