package com.goalguard.backend.content;

import java.util.List;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tournaments")
class TournamentController {
    private final TournamentService tournaments;

    TournamentController(TournamentService tournaments) {
        this.tournaments = tournaments;
    }

    @GetMapping
    List<TournamentDto.Response> list() {
        return tournaments.all();
    }

    @GetMapping("/search")
    List<TournamentDto.Response> search(@RequestParam(defaultValue = "undefined") String keyword) {
        return tournaments.search(keyword);
    }

    @GetMapping("/user/{id}")
    List<TournamentDto.UserResponse> userTournaments(@PathVariable String id) {
        return tournaments.byUser(id);
    }

    @GetMapping("/{id}")
    ResponseEntity<?> detail(@PathVariable String id) {
        return tournaments.byId(id)
            .<ResponseEntity<?>>map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.status(404).body(Map.of("message", "Tournament not found")));
    }

    @PostMapping
    TournamentDto.Changed create(@RequestBody TournamentDto.Request body) {
        return tournaments.create(body);
    }

    @PutMapping("/{id}")
    ResponseEntity<?> update(@PathVariable String id, @RequestBody TournamentDto.Request body) {
        return tournaments.update(id, body).<ResponseEntity<?>>map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.internalServerError().body(Map.of("message", "Error updating tournament")));
    }

    @PutMapping("/{id}/approve")
    ResponseEntity<Map<String, String>> approve(@PathVariable String id, @RequestBody TournamentDto.Approval body) {
        if (!tournaments.approve(id, body.approvalStatus())) {
            return ResponseEntity.status(404).body(Map.of("message", "Tournament not found"));
        }
        return ResponseEntity.ok(Map.of("message", "Tournament approval status updated successfully"));
    }

    @DeleteMapping("/{id}")
    Map<String, String> delete(@PathVariable String id) {
        tournaments.delete(id);
        return Map.of("message", "Tournament deleted successfully");
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<Map<String, String>> databaseError() {
        return ResponseEntity.internalServerError().body(Map.of("message", "Tournament operation failed"));
    }
}
