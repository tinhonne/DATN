package com.goalguard.backend.booking;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static com.goalguard.backend.booking.BookingDtos.*;

@RestController
@RequestMapping("/api/residence-rules")
class ResidenceRulesController {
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
    ResponseEntity<Object> add(@RequestBody ResidenceRuleRequest body) {
        return service.add(body);
    }

    @PutMapping("/{ruleId}")
    ResponseEntity<Object> update(@PathVariable("ruleId") String id, @RequestBody ResidenceRuleRequest body) {
        return service.update(id, body);
    }

    @DeleteMapping("/{ruleId}")
    ResponseEntity<Object> delete(@PathVariable("ruleId") String id) {
        return service.delete(id);
    }
}
