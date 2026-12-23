package com.goalguard.backend.controller.content;

import com.goalguard.backend.base.response.BaseResponse;

import lombok.RequiredArgsConstructor;
import com.goalguard.backend.exception.error.CommonError;
import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.ContentError;
import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.dto.request.content.CreateTournamentRequest;
import com.goalguard.backend.dto.request.content.TournamentApprovalRequest;
import com.goalguard.backend.dto.request.content.UpdateTournamentRequest;
import com.goalguard.backend.dto.response.content.ContentMessageResponse;
import com.goalguard.backend.dto.response.content.TournamentChangedResponse;
import com.goalguard.backend.dto.response.content.TournamentResponse;
import com.goalguard.backend.dto.response.content.UserTournamentResponse;
import com.goalguard.backend.service.content.TournamentService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class TournamentController {
    private final TournamentService tournaments;

    @GetMapping(ApiRoutes.TOURNAMENT_LIST)
    BaseResponse<List<TournamentResponse>> list() {
        return BaseResponse.success(tournaments.all());
    }

    @GetMapping(ApiRoutes.TOURNAMENT_SEARCH)
    BaseResponse<List<TournamentResponse>> search(@RequestParam(defaultValue = "undefined") String keyword) {
        return BaseResponse.success(tournaments.search(keyword));
    }

    @GetMapping(ApiRoutes.TOURNAMENT_USER_TOURNAMENTS)
    BaseResponse<List<UserTournamentResponse>> userTournaments(@PathVariable String id) {
        return BaseResponse.success(tournaments.byUser(id));
    }

    @GetMapping(ApiRoutes.TOURNAMENT_DETAIL)
    BaseResponse<TournamentResponse> detail(@PathVariable String id) {
        return tournaments.byId(id)
            .map(BaseResponse::success)
            .orElseThrow(() -> new AppException(ContentError.TOURNAMENT_NOT_FOUND));
    }

    @PostMapping(ApiRoutes.TOURNAMENT_CREATE)
    BaseResponse<TournamentChangedResponse> create(@Valid @RequestBody CreateTournamentRequest body) {
        return BaseResponse.success(tournaments.create(body));
    }

    @PutMapping(ApiRoutes.TOURNAMENT_UPDATE)
    BaseResponse<TournamentChangedResponse> update(@PathVariable String id, @Valid @RequestBody UpdateTournamentRequest body) {
        return tournaments.update(id, body).map(BaseResponse::success)
            .orElseThrow(() -> new AppException(CommonError.INVALID_INPUT));
    }

    @PutMapping(ApiRoutes.TOURNAMENT_APPROVE)
    BaseResponse<ContentMessageResponse> approve(@PathVariable String id, @Valid @RequestBody TournamentApprovalRequest body) {
        if (!tournaments.approve(id, body.approvalStatus())) {
            throw new AppException(ContentError.TOURNAMENT_NOT_FOUND);
        }
        return BaseResponse.success("Tournament approval status updated successfully", new ContentMessageResponse("Tournament approval status updated successfully"));
    }

    @DeleteMapping(ApiRoutes.TOURNAMENT_DELETE)
    BaseResponse<ContentMessageResponse> delete(@PathVariable String id) {
        tournaments.delete(id);
        return BaseResponse.success("Tournament deleted successfully", new ContentMessageResponse("Tournament deleted successfully"));
    }
}
