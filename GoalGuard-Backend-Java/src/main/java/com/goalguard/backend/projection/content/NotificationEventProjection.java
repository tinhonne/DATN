package com.goalguard.backend.projection.content;

public record NotificationEventProjection(long id, Long customer, Long owner, String label, String status) {}
