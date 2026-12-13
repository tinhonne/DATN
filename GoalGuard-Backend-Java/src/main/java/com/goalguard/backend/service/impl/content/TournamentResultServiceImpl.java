package com.goalguard.backend.service.impl.content;

import static com.goalguard.backend.util.content.ContentRequestValues.integer;
import static com.goalguard.backend.util.content.ContentRequestValues.text;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.goalguard.backend.dto.request.content.TournamentResultRequest;
import com.goalguard.backend.dto.response.content.NamedTournamentResultResponse;
import com.goalguard.backend.dto.response.content.TournamentResultChangedResponse;
import com.goalguard.backend.dto.response.content.TournamentResultResponse;
import com.goalguard.backend.entity.content.TournamentResultEntity;
import com.goalguard.backend.repository.content.TournamentResultRepository;
import com.goalguard.backend.service.content.TournamentResultService;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TournamentResultServiceImpl implements TournamentResultService {
    private final TournamentResultRepository results;

    public TournamentResultServiceImpl(TournamentResultRepository results) {
        this.results = results;
    }

    @Override
    public List<NamedTournamentResultResponse> all() {
        return results.findNamedResults().stream().map(TournamentResultServiceImpl::toNamedResponse).toList();
    }

    @Override
    public List<TournamentResultResponse> search(String keyword) {
        return results.search("%" + keyword + "%").stream().map(TournamentResultServiceImpl::toResponse).toList();
    }

    @Override
    public List<NamedTournamentResultResponse> byUser(String id) {
        return results.findNamedResultsByUser(id).stream().map(TournamentResultServiceImpl::toNamedResponse).toList();
    }

    @Override
    public Optional<TournamentResultResponse> byTournament(String id) {
        return results.findFirstByLegacyTournamentId(id).map(TournamentResultServiceImpl::toResponse);
    }

    @Override
    public TournamentResultChangedResponse create(TournamentResultRequest body) {
        var result = new TournamentResultEntity();
        result.setTournamentId(integer(body.value("tournament_id")));
        result.setResultInfo(text(body.value("result_info")));
        result.setImage(text(body.value("image")));
        Integer id = results.save(result).getId();
        return changed(body, JsonNodeFactory.instance.numberNode(id));
    }

    @Override
    @Transactional
    public Optional<TournamentResultChangedResponse> update(String id, TournamentResultRequest body) {
        if (!body.hasUpdates()) {
            return Optional.empty();
        }
        results.findByLegacyId(id).ifPresent(result -> {
            if (body.fields().has("tournament_id")) {
                result.setTournamentId(integer(body.value("tournament_id")));
            }
            if (body.fields().has("result_info")) {
                result.setResultInfo(text(body.value("result_info")));
            }
            if (body.fields().has("image")) {
                result.setImage(text(body.value("image")));
            }
        });
        return Optional.of(changed(body, JsonNodeFactory.instance.textNode(id)));
    }

    @Override
    @Transactional
    public void delete(String id) {
        results.deleteByLegacyId(id);
    }

    private static TournamentResultResponse toResponse(TournamentResultEntity result) {
        return new TournamentResultResponse(result.getId(), result.getTournamentId(), result.getResultInfo(),
            result.getImage());
    }

    private static NamedTournamentResultResponse toNamedResponse(TournamentResultRepository.NamedResult result) {
        return new NamedTournamentResultResponse(new TournamentResultResponse(result.getId(),
            result.getTournamentId(), result.getResultInfo(), result.getImage()), result.getTournamentName());
    }

    private static TournamentResultChangedResponse changed(TournamentResultRequest request, JsonNode id) {
        ObjectNode response = JsonNodeFactory.instance.objectNode();
        response.set("id", id);
        request.echoFields(response);
        return new TournamentResultChangedResponse(response);
    }
}
