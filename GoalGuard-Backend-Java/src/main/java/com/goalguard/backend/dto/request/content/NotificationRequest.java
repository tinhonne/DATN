package com.goalguard.backend.dto.request.content;

import java.util.List;

public record NotificationRequest(String title, String content, String role, List<String> emails) {}
