package com.goalguard.backend.controller.content;

import com.goalguard.backend.dto.request.CreateRequest;
import com.goalguard.backend.dto.request.content.TournamentApprovalRequest;
import com.goalguard.backend.dto.request.content.TournamentRequest;
import com.goalguard.backend.dto.response.content.ContentMessageResponse;
import com.goalguard.backend.dto.response.content.TournamentChangedResponse;
import com.goalguard.backend.dto.response.content.TournamentResponse;
import com.goalguard.backend.dto.response.content.UserTournamentResponse;
import com.goalguard.backend.service.content.TournamentService;
import jakarta.validation.Valid;
import jakarta.validation.groups.Default;
import java.util.List;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tournaments")
public class TournamentController {
    private final TournamentService tournaments;

    public TournamentController(TournamentService tournaments) {
        this.tournaments = tournaments;
    }

    @GetMapping
    List<TournamentResponse> list() {
        return tournaments.all();
    }

    @GetMapping("/search")
    List<TournamentResponse> search(@RequestParam(defaultValue = "undefined") String keyword) {
        return tournaments.search(keyword);
    }

    @GetMapping("/user/{id}")
    List<UserTournamentResponse> userTournaments(@PathVariable String id) {
        return tournaments.byUser(id);
    }

    @GetMapping("/{id}")
    ResponseEntity<?> detail(@PathVariable String id) {
        return tournaments.byId(id)
            .<ResponseEntity<?>>map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.status(404).body(new ContentMessageResponse("Tournament not found")));
    }

    @PostMapping
    TournamentChangedResponse create(@Validated({Default.class, CreateRequest.class}) @RequestBody TournamentRequest body) {
        return tournaments.create(body);
    }

    @PutMapping("/{id}")
    ResponseEntity<?> update(@PathVariable String id, @Valid @RequestBody TournamentRequest body) {
        return tournaments.update(id, body).<ResponseEntity<?>>map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.internalServerError().body(new ContentMessageResponse("Error updating tournament")));
    }

    @PutMapping("/{id}/approve")
    ResponseEntity<ContentMessageResponse> approve(@PathVariable String id, @Valid @RequestBody TournamentApprovalRequest body) {
        if (!tournaments.approve(id, body.approvalStatus())) {
            return ResponseEntity.status(404).body(new ContentMessageResponse("Tournament not found"));
        }
        return ResponseEntity.ok(new ContentMessageResponse("Tournament approval status updated successfully"));
    }

    @DeleteMapping("/{id}")
    ContentMessageResponse delete(@PathVariable String id) {
        tournaments.delete(id);
        return new ContentMessageResponse("Tournament deleted successfully");
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<ContentMessageResponse> databaseError() {
        return ResponseEntity.internalServerError().body(new ContentMessageResponse("Tournament operation failed"));
    }
}
