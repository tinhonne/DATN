package com.goalguard.backend.auth;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

import static com.goalguard.backend.auth.AccountDtos.*;

@RestController
@RequestMapping("/api/user")
class UserController {
    private final UserService service;

    UserController(UserService service) {
        this.service = service;
    }

    @PostMapping("/search")
    ResponseEntity<?> listUsers(@RequestParam(defaultValue = "1") long page,
                                @RequestParam(defaultValue = "10000") int limit) {
        return service.listUsers(page, limit).toHttp();
    }

    @GetMapping("/searchByEmail")
    Data<List<UserView>> searchByEmail(@RequestParam(defaultValue = "undefined") String email) {
        return service.searchByEmail(email);
    }

    @GetMapping("/profile")
    ResponseEntity<?> profile(@RequestAttribute(LegacyToken.ATTRIBUTE) LegacyToken.Claims claims) {
        return service.profile(claims).toHttp();
    }

    @GetMapping("/profile/{id}")
    ResponseEntity<?> profileById(@PathVariable long id) {
        return service.profileById(id).toHttp();
    }

    @PostMapping
    ResponseEntity<?> create(@RequestBody UserWrite request) {
        return service.create(request).toHttp();
    }

    @PutMapping("/{id}")
    ResponseEntity<?> update(@PathVariable long id, @RequestBody UserWrite request) {
        return service.update(id, request).toHttp();
    }

    @PutMapping("/updateProfile/{id}")
    ResponseEntity<?> updateProfile(@PathVariable long id, @RequestBody Map<String, Object> fields) {
        return service.updateProfile(id, ProfileUpdate.from(fields)).toHttp();
    }

    @PutMapping("/changePassword/{id}")
    ResponseEntity<?> changePassword(@PathVariable long id, @RequestBody ChangePassword request) {
        return service.changePassword(id, request).toHttp();
    }

    @DeleteMapping("/{id}")
    ResponseEntity<?> delete(@PathVariable long id) {
        return service.delete(id).toHttp();
    }
}
