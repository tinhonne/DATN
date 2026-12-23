package com.goalguard.backend.controller.content;

import com.goalguard.backend.base.response.BaseResponse;

import lombok.RequiredArgsConstructor;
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
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class TournamentResultController {
    private final TournamentResultService results;

    @GetMapping(ApiRoutes.TOURNAMENT_RESULT_LIST)
    BaseResponse<List<NamedTournamentResultResponse>> list() {
        return BaseResponse.success(results.all());
    }

    @GetMapping(ApiRoutes.TOURNAMENT_RESULT_SEARCH)
    BaseResponse<List<TournamentResultResponse>> search(@RequestParam(defaultValue = "undefined") String keyword) {
        return BaseResponse.success(results.search(keyword));
    }

    @GetMapping(ApiRoutes.TOURNAMENT_RESULT_BY_USER)
    BaseResponse<List<NamedTournamentResultResponse>> byUser(@PathVariable String userId) {
        return BaseResponse.success(results.byUser(userId));
    }

    @GetMapping(ApiRoutes.TOURNAMENT_RESULT_DETAIL)
    BaseResponse<TournamentResultResponse> detail(@PathVariable String id) {
        return BaseResponse.success(results.byTournament(id)
            .orElseThrow(() -> new AppException(ContentError.RESULT_NOT_FOUND)));
    }

    @PostMapping(ApiRoutes.TOURNAMENT_RESULT_CREATE)
    BaseResponse<TournamentResultChangedResponse> create(@Valid @RequestBody CreateTournamentResultRequest body) {
        return BaseResponse.success(results.create(body));
    }

    @PutMapping(ApiRoutes.TOURNAMENT_RESULT_UPDATE)
    BaseResponse<TournamentResultChangedResponse> update(@PathVariable String id, @Valid @RequestBody UpdateTournamentResultRequest body) {
        return results.update(id, body).map(BaseResponse::success)
            .orElseThrow(() -> new AppException(CommonError.INVALID_INPUT));
    }

    @DeleteMapping(ApiRoutes.TOURNAMENT_RESULT_DELETE)
    BaseResponse<ContentMessageResponse> delete(@PathVariable String id) {
        results.delete(id);
        return BaseResponse.success("Tournament result deleted successfully", new ContentMessageResponse("Tournament result deleted successfully"));
    }
}
