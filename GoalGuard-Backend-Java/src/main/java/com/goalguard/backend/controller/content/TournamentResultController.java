package com.goalguard.backend.controller.content;

import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.CommonError;
import com.goalguard.backend.exception.error.ContentError;
import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.dto.request.content.CreateTournamentResultRequest;
import com.goalguard.backend.dto.request.content.UpdateTournamentResultRequest;
import com.goalguard.backend.dto.response.content.ContentMessageResponse;
import com.goalguard.backend.dto.response.content.NamedTournamentResultResponse;
import com.goalguard.backend.dto.response.content.TournamentResultChangedResponse;
import com.goalguard.backend.dto.response.content.TournamentResultResponse;
import com.goalguard.backend.service.content.TournamentResultService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class TournamentResultController {
    private final TournamentResultService results;

    public TournamentResultController(TournamentResultService results) {
        this.results = results;
    }

    @GetMapping(ApiRoutes.TOURNAMENT_RESULT_LIST)
    List<NamedTournamentResultResponse> list() {
        return results.all();
    }

    @GetMapping(ApiRoutes.TOURNAMENT_RESULT_SEARCH)
    List<TournamentResultResponse> search(@RequestParam(defaultValue = "undefined") String keyword) {
        return results.search(keyword);
    }

    @GetMapping(ApiRoutes.TOURNAMENT_RESULT_BY_USER)
    List<NamedTournamentResultResponse> byUser(@PathVariable String userId) {
        return results.byUser(userId);
    }

    @GetMapping(ApiRoutes.TOURNAMENT_RESULT_DETAIL)
    Object detail(@PathVariable String id) {
        return results.byTournament(id).<Object>map(result -> result)
            .orElseThrow(() -> new AppException(ContentError.RESULT_NOT_FOUND));
    }

    @PostMapping(ApiRoutes.TOURNAMENT_RESULT_CREATE)
    TournamentResultChangedResponse create(@Valid @RequestBody CreateTournamentResultRequest body) {
        return results.create(body);
    }

    @PutMapping(ApiRoutes.TOURNAMENT_RESULT_UPDATE)
    ResponseEntity<?> update(@PathVariable String id, @Valid @RequestBody UpdateTournamentResultRequest body) {
        return results.update(id, body).<ResponseEntity<?>>map(ResponseEntity::ok)
            .orElseThrow(() -> new AppException(CommonError.INVALID_INPUT));
    }

    @DeleteMapping(ApiRoutes.TOURNAMENT_RESULT_DELETE)
    ContentMessageResponse delete(@PathVariable String id) {
        results.delete(id);
        return new ContentMessageResponse("Tournament result deleted successfully");
    }
}
