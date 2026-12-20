package com.goalguard.backend.controller.content;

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
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class TournamentController {
    private final TournamentService tournaments;

    public TournamentController(TournamentService tournaments) {
        this.tournaments = tournaments;
    }

    @GetMapping(ApiRoutes.TOURNAMENT_LIST)
    List<TournamentResponse> list() {
        return tournaments.all();
    }

    @GetMapping(ApiRoutes.TOURNAMENT_SEARCH)
    List<TournamentResponse> search(@RequestParam(defaultValue = "undefined") String keyword) {
        return tournaments.search(keyword);
    }

    @GetMapping(ApiRoutes.TOURNAMENT_USER_TOURNAMENTS)
    List<UserTournamentResponse> userTournaments(@PathVariable String id) {
        return tournaments.byUser(id);
    }

    @GetMapping(ApiRoutes.TOURNAMENT_DETAIL)
    ResponseEntity<?> detail(@PathVariable String id) {
        return tournaments.byId(id)
            .<ResponseEntity<?>>map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.status(404).body(new ContentMessageResponse("Tournament not found")));
    }

    @PostMapping(ApiRoutes.TOURNAMENT_CREATE)
    TournamentChangedResponse create(@Valid @RequestBody CreateTournamentRequest body) {
        return tournaments.create(body);
    }

    @PutMapping(ApiRoutes.TOURNAMENT_UPDATE)
    ResponseEntity<?> update(@PathVariable String id, @Valid @RequestBody UpdateTournamentRequest body) {
        return tournaments.update(id, body).<ResponseEntity<?>>map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.internalServerError().body(new ContentMessageResponse("Error updating tournament")));
    }

    @PutMapping(ApiRoutes.TOURNAMENT_APPROVE)
    ResponseEntity<ContentMessageResponse> approve(@PathVariable String id, @Valid @RequestBody TournamentApprovalRequest body) {
        if (!tournaments.approve(id, body.approvalStatus())) {
            return ResponseEntity.status(404).body(new ContentMessageResponse("Tournament not found"));
        }
        return ResponseEntity.ok(new ContentMessageResponse("Tournament approval status updated successfully"));
    }

    @DeleteMapping(ApiRoutes.TOURNAMENT_DELETE)
    ContentMessageResponse delete(@PathVariable String id) {
        tournaments.delete(id);
        return new ContentMessageResponse("Tournament deleted successfully");
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<ContentMessageResponse> databaseError() {
        return ResponseEntity.internalServerError().body(new ContentMessageResponse("Tournament operation failed"));
    }
}
