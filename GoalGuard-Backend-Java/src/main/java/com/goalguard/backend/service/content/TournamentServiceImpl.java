package com.goalguard.backend.service.content;

import com.goalguard.backend.projection.content.UserTournamentProjection;
import lombok.RequiredArgsConstructor;
import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.ContentError;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.goalguard.backend.dto.request.content.CreateTournamentRequest;
import com.goalguard.backend.dto.request.content.UpdateTournamentRequest;
import com.goalguard.backend.dto.response.content.TournamentChangedResponse;
import com.goalguard.backend.dto.response.content.TournamentResponse;
import com.goalguard.backend.dto.response.content.UserTournamentResponse;
import com.goalguard.backend.entity.content.TournamentEntity;
import com.goalguard.backend.repository.content.TournamentRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.goalguard.backend.util.content.ContentRequestValues.hasValue;
import static com.goalguard.backend.util.content.ContentRequestValues.integer;
import static com.goalguard.backend.util.content.ContentRequestValues.text;

@Service
@RequiredArgsConstructor
public class TournamentServiceImpl implements TournamentService {
    private static final List<String> REQUEST_FIELDS = List.of("name", "info", "teams", "matches", "group_count", "prizes",
        "status", "approval_status", "id_users", "image");
    private final NotificationService notices;
    private final TournamentRepository tournaments;

    @Override
    public List<TournamentResponse> all() {
        return tournaments.findAll().stream().map(TournamentServiceImpl::toResponse).toList();
    }

    @Override
    public List<TournamentResponse> search(String keyword) {
        return tournaments.search("%" + keyword + "%").stream().map(TournamentServiceImpl::toResponse).toList();
    }

    @Override
    public List<UserTournamentResponse> byUser(String id) {
        return tournaments.findByUser(id).stream().map(TournamentServiceImpl::toUserResponse).toList();
    }

    @Override
    public Optional<TournamentResponse> byId(String id) {
        return tournaments.findByLegacyId(id).map(TournamentServiceImpl::toResponse);
    }

    @Override
    @Transactional
    public TournamentChangedResponse create(CreateTournamentRequest body) {
        var tournament = new TournamentEntity();
        tournament.setName(text(body.value("name")));
        tournament.setInfo(text(body.value("info")));
        tournament.setTeams(integer(body.value("teams")));
        tournament.setMatches(integer(body.value("matches")));
        tournament.setGroupCount(integer(body.value("group_count")));
        tournament.setPrizes(integer(body.value("prizes")));
        tournament.setStatus(text(body.value("status")));
        tournament.setApprovalStatus(java.util.Objects.requireNonNullElse(text(body.value("approval_status")), "pending"));
        tournament.setUserId(integer(body.value("id_users")));
        tournament.setImage(text(body.value("image")));
        Integer id = tournaments.save(tournament).getId();
        if ("pending".equals(tournament.getApprovalStatus())) notices.tournamentPendingApproval(id, tournament.getName());
        return changed(body.fields(), JsonNodeFactory.instance.numberNode(id));
    }

    @Override
    @Transactional
    public Optional<TournamentChangedResponse> update(String id, UpdateTournamentRequest body) {
        if (REQUEST_FIELDS.stream().noneMatch(field -> hasValue(body.value(field)))) {
            return Optional.empty();
        }
        var tournament = tournaments.findByLegacyId(id)
            .orElseThrow(() -> new AppException(ContentError.TOURNAMENT_NOT_FOUND));
        applyUpdates(tournament, body);
        return Optional.of(changed(body.fields(), JsonNodeFactory.instance.textNode(id)));
    }

    @Override
    @Transactional
    public boolean approve(String id, String approvalStatus) {
        var tournament = tournaments.findByLegacyId(id);
        tournament.ifPresent(entity -> {
            if (!java.util.Objects.equals(entity.getApprovalStatus(), approvalStatus)) {
                notices.tournament(entity.getId(), entity.getUserId(), entity.getName(), approvalStatus);
                entity.setApprovalStatus(approvalStatus);
            }
        });
        return tournament.isPresent();
    }

    @Override
    @Transactional
    public void delete(String id) {
        tournaments.deleteByLegacyId(id);
    }

    private void applyUpdates(TournamentEntity tournament, UpdateTournamentRequest body) {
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
            tournament.setName(text(name));
        }
        if (hasValue(info)) {
            tournament.setInfo(text(info));
        }
        if (hasValue(teams)) {
            tournament.setTeams(integer(teams));
        }
        if (hasValue(matches)) {
            tournament.setMatches(integer(matches));
        }
        if (hasValue(groupCount)) {
            tournament.setGroupCount(integer(groupCount));
        }
        if (hasValue(prizes)) {
            tournament.setPrizes(integer(prizes));
        }
        if (hasValue(status)) {
            tournament.setStatus(text(status));
        }
        if (hasValue(approval)) {
            tournament.setApprovalStatus(text(approval));
        }
        if (hasValue(userId)) {
            tournament.setUserId(integer(userId));
        }
        if (hasValue(image)) {
            tournament.setImage(text(image));
        }
    }

    private static TournamentResponse toResponse(TournamentEntity tournament) {
        return new TournamentResponse(tournament.getId(), tournament.getName(), tournament.getInfo(),
            tournament.getTeams(), tournament.getMatches(), tournament.getGroupCount(), tournament.getPrizes(),
            tournament.getStatus(), tournament.getApprovalStatus(), tournament.getUserId(), tournament.getImage());
    }

    private static UserTournamentResponse toUserResponse(UserTournamentProjection tournament) {
        return new UserTournamentResponse(new TournamentResponse(tournament.getId(), tournament.getName(),
            tournament.getInfo(), tournament.getTeams(), tournament.getMatches(), tournament.getGroupCount(),
            tournament.getPrizes(), tournament.getStatus(), tournament.getApprovalStatus(), tournament.getUserId(),
            tournament.getImage()), tournament.getUserName());
    }

    private static TournamentChangedResponse changed(ObjectNode request, JsonNode id) {
        ObjectNode response = JsonNodeFactory.instance.objectNode();
        response.set("id", id);
        for (String field : REQUEST_FIELDS) {
            if (request.has(field)) {
                response.set(field, request.get(field));
            }
        }
        return new TournamentChangedResponse(response);
    }
}
