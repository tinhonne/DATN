package com.goalguard.backend.content;

import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tournament-results")
class TournamentResultController {
    private final TournamentRepository tournaments;

    TournamentResultController(TournamentRepository tournaments) {
        this.tournaments = tournaments;
    }

    @GetMapping
    Object list() {
        return tournaments.results();
    }

    @GetMapping("/search")
    Object search(@RequestParam(defaultValue = "undefined") String keyword) {
        return tournaments.searchResults(keyword);
    }

    @GetMapping("/tournament-results/{userId}")
    Object byUser(@PathVariable String userId) {
        return tournaments.resultsByUser(userId);
    }

    @GetMapping("/{id}")
    Map<String, Object> detail(@PathVariable String id) {
        return tournaments.resultByTournament(id)
            .orElseGet(() -> Map.of("message", "Tournament result not found"));
    }

    @PostMapping
    Map<String, Object> create(@RequestBody Map<String, Object> body) {
        return tournaments.createResult(body);
    }

    @PutMapping("/{id}")
    ResponseEntity<Map<String, Object>> update(@PathVariable String id, @RequestBody Map<String, Object> body) {
        if (!tournaments.hasResultUpdateFields(body)) {
            return ResponseEntity.badRequest().body(Map.of("message", "No fields provided for update"));
        }
        return ResponseEntity.ok(tournaments.updateResult(id, body));
    }

    @DeleteMapping("/{id}")
    Map<String, String> delete(@PathVariable String id) {
        tournaments.deleteResult(id);
        return Map.of("message", "Tournament result deleted successfully");
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<Map<String, String>> databaseError() {
        return ResponseEntity.internalServerError().body(Map.of("message", "Tournament result operation failed"));
    }
}
