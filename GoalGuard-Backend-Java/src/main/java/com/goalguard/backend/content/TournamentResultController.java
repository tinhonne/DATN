package com.goalguard.backend.content;

import java.util.List;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tournament-results")
class TournamentResultController {
    private final TournamentResultService results;

    TournamentResultController(TournamentResultService results) {
        this.results = results;
    }

    @GetMapping
    List<TournamentResultDto.NamedResponse> list() {
        return results.all();
    }

    @GetMapping("/search")
    List<TournamentResultDto.Response> search(@RequestParam(defaultValue = "undefined") String keyword) {
        return results.search(keyword);
    }

    @GetMapping("/tournament-results/{userId}")
    List<TournamentResultDto.NamedResponse> byUser(@PathVariable String userId) {
        return results.byUser(userId);
    }

    @GetMapping("/{id}")
    Object detail(@PathVariable String id) {
        return results.byTournament(id).<Object>map(result -> result)
            .orElseGet(() -> Map.of("message", "Tournament result not found"));
    }

    @PostMapping
    TournamentResultDto.Changed create(@RequestBody TournamentResultDto.Request body) {
        return results.create(body);
    }

    @PutMapping("/{id}")
    ResponseEntity<?> update(@PathVariable String id, @RequestBody TournamentResultDto.Request body) {
        return results.update(id, body).<ResponseEntity<?>>map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.badRequest().body(Map.of("message", "No fields provided for update")));
    }

    @DeleteMapping("/{id}")
    Map<String, String> delete(@PathVariable String id) {
        results.delete(id);
        return Map.of("message", "Tournament result deleted successfully");
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<Map<String, String>> databaseError() {
        return ResponseEntity.internalServerError().body(Map.of("message", "Tournament result operation failed"));
    }
}
