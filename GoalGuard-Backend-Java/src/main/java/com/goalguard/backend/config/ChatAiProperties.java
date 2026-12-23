package com.goalguard.backend.config;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Max;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import java.time.ZoneId;

@Validated
@ConfigurationProperties("goalguard.chat.ai")
public record ChatAiProperties(@PositiveOrZero int maxRequestsPerMinute, @PositiveOrZero int maxRequestsPerDay,
    @Positive @Max(20) int maxCallsPerTurn, @Positive int quotaCooldownSeconds, String quotaTimezone) {
    public ChatAiProperties { ZoneId.of(quotaTimezone); }
    public ZoneId zoneId() { return ZoneId.of(quotaTimezone); }
}
