package com.goalguard.backend.content;

import java.util.List;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
class NotificationController {
    private final NotificationService notifications;

    NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    List<NotificationDto.Response> list() {
        return notifications.list();
    }

    @GetMapping("/{role}")
    List<NotificationDto.Response> byRole(@PathVariable String role) {
        return notifications.byRole(role);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    NotificationDto.Created create(@RequestBody NotificationDto.Request body) {
        return notifications.create(body);
    }

    @PostMapping("/createNotificationByEmail")
    @ResponseStatus(HttpStatus.CREATED)
    NotificationDto.Created createByEmail(@RequestBody NotificationDto.Request body) {
        return notifications.createByEmail(body);
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<Map<String, String>> databaseError() {
        return ResponseEntity.internalServerError().body(Map.of("message", "Internal Server Error"));
    }
}
