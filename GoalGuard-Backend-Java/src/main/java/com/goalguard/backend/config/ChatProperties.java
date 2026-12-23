package com.goalguard.backend.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import java.time.ZoneId;

@Validated
@ConfigurationProperties("goalguard.chat")
public record ChatProperties(
    @Positive @Max(100) int searchLimit,
    @Positive @Max(200) int historyLimit,
    @Positive @Max(100) int memoryLimit,
    @Positive @Max(10) int maxToolRounds,
    @Positive @Max(1000) int rateMaxMessages,
    @Positive @Max(3600) int rateWindowSeconds,
    @Positive @Max(100000) int rateCapacity,
    @Positive @Max(365) int retentionDays,
    @Positive @Max(120000) int timeoutMs,
    @Positive @Max(20000) int maxReplyChars,
    @Positive @Max(10000) int policyMaxChars,
    @NotBlank String timezone
) {
    public ChatProperties {
        if (memoryLimit > historyLimit || memoryLimit < 2 || historyLimit < 2
            || memoryLimit % 2 != 0 || historyLimit % 2 != 0) {
            throw new IllegalArgumentException("Chat history and memory limits must be even, memory <= history");
        }
        ZoneId.of(timezone);
    }
    public ZoneId zoneId() { return ZoneId.of(timezone); }
}
