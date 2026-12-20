package com.goalguard.backend.controller.booking;

import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.dto.request.booking.CreateResidenceRuleRequest;
import com.goalguard.backend.dto.request.booking.UpdateResidenceRuleRequest;
import com.goalguard.backend.service.booking.ResidenceRulesService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class ResidenceRulesController {
    private final ResidenceRulesService service;

    ResidenceRulesController(ResidenceRulesService service) {
        this.service = service;
    }

    @GetMapping({ApiRoutes.RESIDENCE_RULES_ALL, ApiRoutes.RESIDENCE_RULES_ALL_WITH_SLASH})
    ResponseEntity<Object> all() {
        return service.all();
    }

    @GetMapping(ApiRoutes.RESIDENCE_RULES_SEARCH)
    ResponseEntity<Object> search(@RequestParam(name = "query", required = false) String query) {
        return service.search(query);
    }

    @GetMapping(ApiRoutes.RESIDENCE_RULES_FIND)
    ResponseEntity<Object> find(@PathVariable("ruleId") String id) {
        return service.find(id);
    }

    @PostMapping({ApiRoutes.RESIDENCE_RULES_ADD, ApiRoutes.RESIDENCE_RULES_ADD_WITH_SLASH})
    ResponseEntity<Object> add(@Valid @RequestBody CreateResidenceRuleRequest body) {
        return service.add(body);
    }

    @PutMapping(ApiRoutes.RESIDENCE_RULES_UPDATE)
    ResponseEntity<Object> update(@PathVariable("ruleId") String id, @Valid @RequestBody UpdateResidenceRuleRequest body) {
        return service.update(id, body);
    }

    @DeleteMapping(ApiRoutes.RESIDENCE_RULES_DELETE)
    ResponseEntity<Object> delete(@PathVariable("ruleId") String id) {
        return service.delete(id);
    }
}
