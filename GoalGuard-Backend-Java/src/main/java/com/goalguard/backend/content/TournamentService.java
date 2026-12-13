package com.goalguard.backend.content;

import static com.goalguard.backend.content.ContentRequestValues.hasValue;
import static com.goalguard.backend.content.ContentRequestValues.integer;
import static com.goalguard.backend.content.ContentRequestValues.text;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class TournamentService {
    private final TournamentRepository tournaments;

    TournamentService(TournamentRepository tournaments) {
        this.tournaments = tournaments;
    }

    List<TournamentDto.Response> all() {
        return tournaments.findAll().stream().map(TournamentDto.Response::from).toList();
    }

    List<TournamentDto.Response> search(String keyword) {
        return tournaments.search("%" + keyword + "%").stream().map(TournamentDto.Response::from).toList();
    }

    List<TournamentDto.UserResponse> byUser(String id) {
        return tournaments.findByUser(id).stream().map(TournamentDto.UserResponse::from).toList();
    }

    Optional<TournamentDto.Response> byId(String id) {
        return tournaments.findByLegacyId(id).map(TournamentDto.Response::from);
    }

    TournamentDto.Changed create(TournamentDto.Request body) {
        var tournament = new TournamentEntity();
        tournament.name = text(body.value("name"));
        tournament.info = text(body.value("info"));
        tournament.teams = integer(body.value("teams"));
        tournament.matches = integer(body.value("matches"));
        tournament.groupCount = integer(body.value("group_count"));
        tournament.prizes = integer(body.value("prizes"));
        tournament.status = text(body.value("status"));
        tournament.approvalStatus = text(body.value("approval_status"));
        tournament.userId = integer(body.value("id_users"));
        tournament.image = text(body.value("image"));
        Integer id = tournaments.save(tournament).id;
        return body.response(JsonNodeFactory.instance.numberNode(id));
    }

    @Transactional
    Optional<TournamentDto.Changed> update(String id, TournamentDto.Request body) {
        if (!body.hasUpdates()) {
            return Optional.empty();
        }
        tournaments.findByLegacyId(id).ifPresent(tournament -> applyUpdates(tournament, body));
        return Optional.of(body.response(JsonNodeFactory.instance.textNode(id)));
    }

    @Transactional
    boolean approve(String id, String approvalStatus) {
        var tournament = tournaments.findByLegacyId(id);
        tournament.ifPresent(entity -> entity.approvalStatus = approvalStatus);
        return tournament.isPresent();
    }

    @Transactional
    void delete(String id) {
        tournaments.deleteByLegacyId(id);
    }

    private void applyUpdates(TournamentEntity tournament, TournamentDto.Request body) {
        var name = body.value("name");
        var info = body.value("info");
        var teams = body.value("teams");
        var matches = body.value("matches");
        var groupCount = body.value("group_count");
        var prizes = body.value("prizes");
        var status = body.value("status");
        var approval = body.value("approval_status");
        var userId = body.value("id_users");
        var image = body.value("image");

        if (hasValue(name)) {
            tournament.name = text(name);
        }
        if (hasValue(info)) {
            tournament.info = text(info);
        }
        if (hasValue(teams)) {
            tournament.teams = integer(teams);
        }
        if (hasValue(matches)) {
            tournament.matches = integer(matches);
        }
        if (hasValue(groupCount)) {
            tournament.groupCount = integer(groupCount);
        }
        if (hasValue(prizes)) {
            tournament.prizes = integer(prizes);
        }
        if (hasValue(status)) {
            tournament.status = text(status);
        }
        if (hasValue(approval)) {
            tournament.approvalStatus = text(approval);
        }
        if (hasValue(userId)) {
            tournament.userId = integer(userId);
        }
        if (hasValue(image)) {
            tournament.image = text(image);
        }
    }
}
