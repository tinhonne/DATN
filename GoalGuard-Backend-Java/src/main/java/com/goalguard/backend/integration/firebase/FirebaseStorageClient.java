package com.goalguard.backend.integration.firebase;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.goalguard.backend.config.UploadProperties;
import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.UploadError;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class FirebaseStorageClient {
    private static final Logger LOG = LoggerFactory.getLogger(FirebaseStorageClient.class);
    private final HttpClient http;
    private final ObjectMapper mapper;
    private final String objectsUrl;

    public FirebaseStorageClient(UploadProperties properties, ObjectMapper mapper) {
        URI endpoint = URI.create(properties.firebaseEndpoint());
        // The owner token is an emulator-only credential. Never send it
        // to a cloud host or follow a redirect outside the local emulator.
        if (!"http".equals(endpoint.getScheme())
            || endpoint.getHost() == null
            || !Set.of("localhost", "127.0.0.1", "[::1]").contains(endpoint.getHost())
            || endpoint.getPort() <= 0 || endpoint.getUserInfo() != null
            || endpoint.getQuery() != null || endpoint.getFragment() != null
            || !(endpoint.getPath().isEmpty() || "/".equals(endpoint.getPath()))
            || !properties.firebaseBucket().matches("[a-z0-9][a-z0-9._-]*")) {
            throw new IllegalArgumentException("Configure a local Firebase Storage Emulator endpoint and bucket");
        }
        this.objectsUrl = endpoint.toString().replaceFirst("/$", "")
            + "/v0/b/" + properties.firebaseBucket() + "/o";
        this.mapper = mapper;
        this.http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(properties.timeoutMs()))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    }

    public String upload(String objectName, String contentType, byte[] bytes, long deadlineNanos) {
        String encodedName = encode(objectName);
        long remaining = remainingNanos(deadlineNanos);
        HttpRequest request = HttpRequest.newBuilder(URI.create(objectsUrl + "?name=" + encodedName))
            .timeout(Duration.ofNanos(remaining))
            .header("Authorization", "Bearer owner")
            .header("X-Goog-Upload-Protocol", "raw")
            .header("Content-Type", contentType)
            .POST(HttpRequest.BodyPublishers.ofByteArray(bytes))
            .build();
        var pending = http.sendAsync(request, HttpResponse.BodyHandlers.ofString());
        try {
            var response = pending.get(remainingNanos(deadlineNanos), TimeUnit.NANOSECONDS);
            if (response.statusCode() != 200) {
                LOG.warn("Firebase Storage upload failed with status {}", response.statusCode());
                throw unavailable();
            }
            String token = mapper.readTree(response.body()).path("downloadTokens").asText("").split(",", 2)[0];
            if (token.isBlank()) {
                LOG.warn("Firebase Storage upload did not return a download token");
                throw unavailable();
            }
            remainingNanos(deadlineNanos);
            return objectsUrl + "/" + encodedName + "?alt=media&token=" + encode(token);
        } catch (TimeoutException exception) {
            throw new AppException(UploadError.UPLOAD_TIMEOUT);
        } catch (ExecutionException exception) {
            if (exception.getCause() instanceof HttpTimeoutException) {
                throw new AppException(UploadError.UPLOAD_TIMEOUT);
            }
            LOG.warn("Firebase Storage connection failed: {}", exception.getCause().getClass().getSimpleName());
            throw unavailable();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw unavailable();
        } catch (IOException exception) {
            LOG.warn("Invalid response from Firebase Storage");
            throw unavailable();
        } finally {
            if (!pending.isDone()) {
                pending.cancel(true);
            }
        }
    }

    private static long remainingNanos(long deadlineNanos) {
        long remaining = deadlineNanos - System.nanoTime();
        if (remaining <= 0) {
            throw new AppException(UploadError.UPLOAD_TIMEOUT);
        }
        return remaining;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static AppException unavailable() {
        return new AppException(UploadError.UPLOAD_STORAGE_UNAVAILABLE);
    }
}
