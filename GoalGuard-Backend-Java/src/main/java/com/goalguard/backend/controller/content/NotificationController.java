package com.goalguard.backend.controller.content;

import com.goalguard.backend.dto.request.content.CreateEmailNotificationRequest;
import com.goalguard.backend.dto.request.content.CreateRoleNotificationRequest;
import com.goalguard.backend.dto.response.content.ContentMessageResponse;
import com.goalguard.backend.dto.response.content.NotificationCreatedResponse;
import com.goalguard.backend.dto.response.content.NotificationResponse;
import com.goalguard.backend.service.content.NotificationService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notifications;

    public NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    List<NotificationResponse> list() {
        return notifications.list();
    }

    @GetMapping("/{role}")
    List<NotificationResponse> byRole(@PathVariable String role) {
        return notifications.byRole(role);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    NotificationCreatedResponse create(@Valid @RequestBody CreateRoleNotificationRequest body) {
        return notifications.create(body);
    }

    @PostMapping("/createNotificationByEmail")
    @ResponseStatus(HttpStatus.CREATED)
    NotificationCreatedResponse createByEmail(@Valid @RequestBody CreateEmailNotificationRequest body) {
        return notifications.createByEmail(body);
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<ContentMessageResponse> databaseError() {
        return ResponseEntity.internalServerError().body(new ContentMessageResponse("Internal Server Error"));
    }
}
