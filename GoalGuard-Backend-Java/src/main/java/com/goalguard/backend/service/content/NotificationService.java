package com.goalguard.backend.service.content;

import com.goalguard.backend.dto.request.content.NotificationRequest;
import com.goalguard.backend.dto.response.content.NotificationCreatedResponse;
import com.goalguard.backend.dto.response.content.NotificationResponse;
import java.util.List;

public interface NotificationService {
    List<NotificationResponse> list();

    List<NotificationResponse> byRole(String role);

    NotificationCreatedResponse create(NotificationRequest body);

    NotificationCreatedResponse createByEmail(NotificationRequest body);
}
