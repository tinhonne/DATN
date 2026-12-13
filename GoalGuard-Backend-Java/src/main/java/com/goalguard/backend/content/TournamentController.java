package com.goalguard.backend.content;

import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tournaments")
class TournamentController {
    private final TournamentRepository tournaments;

    TournamentController(TournamentRepository tournaments) {
        this.tournaments = tournaments;
    }

    @GetMapping
    Object list() {
        return tournaments.all();
    }

    @GetMapping("/search")
    Object search(@RequestParam(defaultValue = "undefined") String keyword) {
        return tournaments.search(keyword);
    }

    @GetMapping("/user/{id}")
    Object userTournaments(@PathVariable String id) {
        return tournaments.byUser(id);
    }

    @GetMapping("/{id}")
    ResponseEntity<?> detail(@PathVariable String id) {
        return tournaments.byId(id)
            .<ResponseEntity<?>>map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.status(404).body(Map.of("message", "Tournament not found")));
    }

    @PostMapping
    Map<String, Object> create(@RequestBody Map<String, Object> body) {
        return tournaments.create(body);
    }

    @PutMapping("/{id}")
    ResponseEntity<Map<String, Object>> update(@PathVariable String id, @RequestBody Map<String, Object> body) {
        if (!tournaments.hasUpdateFields(body)) {
            return ResponseEntity.internalServerError().body(Map.of("message", "Error updating tournament"));
        }
        return ResponseEntity.ok(tournaments.update(id, body));
    }

    @PutMapping("/{id}/approve")
    ResponseEntity<Map<String, String>> approve(@PathVariable String id, @RequestBody Approval body) {
        if (!tournaments.approve(id, body.approval_status())) {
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

    record Approval(String approval_status) {}
}
