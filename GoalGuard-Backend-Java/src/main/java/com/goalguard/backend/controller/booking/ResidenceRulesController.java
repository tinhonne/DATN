package com.goalguard.backend.controller.booking;

import com.goalguard.backend.dto.request.booking.CreateResidenceRuleRequest;
import com.goalguard.backend.dto.request.booking.UpdateResidenceRuleRequest;
import com.goalguard.backend.service.booking.ResidenceRulesService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/residence-rules")
public class ResidenceRulesController {
    private final ResidenceRulesService service;

    ResidenceRulesController(ResidenceRulesService service) {
        this.service = service;
    }

    @GetMapping({"", "/"})
    ResponseEntity<Object> all() {
        return service.all();
    }

    @GetMapping("/search")
    ResponseEntity<Object> search(@RequestParam(name = "query", required = false) String query) {
        return service.search(query);
    }

    @GetMapping("/{ruleId}")
    ResponseEntity<Object> find(@PathVariable("ruleId") String id) {
        return service.find(id);
    }

    @PostMapping({"", "/"})
    ResponseEntity<Object> add(@Valid @RequestBody CreateResidenceRuleRequest body) {
        return service.add(body);
    }

    @PutMapping("/{ruleId}")
    ResponseEntity<Object> update(@PathVariable("ruleId") String id, @Valid @RequestBody UpdateResidenceRuleRequest body) {
        return service.update(id, body);
    }

    @DeleteMapping("/{ruleId}")
    ResponseEntity<Object> delete(@PathVariable("ruleId") String id) {
        return service.delete(id);
    }
}
