package com.goalguard.backend.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "goalguard.upload")
public record UploadProperties(
    @Positive int timeoutMs,
    @NotNull DataSize maxFileSize,
    @NotBlank String firebaseEndpoint,
    @NotBlank String firebaseBucket
) {
    public UploadProperties {
        if (maxFileSize != null && maxFileSize.toBytes() <= 0) {
            throw new IllegalArgumentException("Upload size must be positive");
        }
    }
}
