package com.goalguard.backend.controller.content;

import com.goalguard.backend.dto.request.content.CreateTournamentResultRequest;
import com.goalguard.backend.dto.request.content.UpdateTournamentResultRequest;
import com.goalguard.backend.dto.response.content.ContentMessageResponse;
import com.goalguard.backend.dto.response.content.NamedTournamentResultResponse;
import com.goalguard.backend.dto.response.content.TournamentResultChangedResponse;
import com.goalguard.backend.dto.response.content.TournamentResultResponse;
import com.goalguard.backend.service.content.TournamentResultService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tournament-results")
public class TournamentResultController {
    private final TournamentResultService results;

    public TournamentResultController(TournamentResultService results) {
        this.results = results;
    }

    @GetMapping
    List<NamedTournamentResultResponse> list() {
        return results.all();
    }

    @GetMapping("/search")
    List<TournamentResultResponse> search(@RequestParam(defaultValue = "undefined") String keyword) {
        return results.search(keyword);
    }

    @GetMapping("/tournament-results/{userId}")
    List<NamedTournamentResultResponse> byUser(@PathVariable String userId) {
        return results.byUser(userId);
    }

    @GetMapping("/{id}")
    Object detail(@PathVariable String id) {
        return results.byTournament(id).<Object>map(result -> result)
            .orElseGet(() -> new ContentMessageResponse("Tournament result not found"));
    }

    @PostMapping
    TournamentResultChangedResponse create(@Valid @RequestBody CreateTournamentResultRequest body) {
        return results.create(body);
    }

    @PutMapping("/{id}")
    ResponseEntity<?> update(@PathVariable String id, @Valid @RequestBody UpdateTournamentResultRequest body) {
        return results.update(id, body).<ResponseEntity<?>>map(ResponseEntity::ok)
            .orElseGet(() -> ResponseEntity.badRequest().body(new ContentMessageResponse("No fields provided for update")));
    }

    @DeleteMapping("/{id}")
    ContentMessageResponse delete(@PathVariable String id) {
        results.delete(id);
        return new ContentMessageResponse("Tournament result deleted successfully");
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<ContentMessageResponse> databaseError() {
        return ResponseEntity.internalServerError().body(new ContentMessageResponse("Tournament result operation failed"));
    }
}
