package com.goalguard.backend.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class MediaStorage {
    private static final Set<String> EXTENSIONS = Set.of(
        ".jpg", ".jpeg", ".png", ".gif", ".webp", ".avif", ".bmp", ".heic", ".heif", ".mp4", ".webm", ".mov");
    private final Path root;

    public MediaStorage(@Value("${goalguard.upload-root}") String root) {
        this.root = Path.of(root).toAbsolutePath().normalize();
    }

    public String save(MultipartFile file, String directory) throws IOException {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (!directory.matches("[a-zA-Z0-9_-]+(?:/[a-zA-Z0-9_-]+)*")) {
            throw new IllegalArgumentException("Invalid upload directory");
        }
        String originalName = file.getOriginalFilename();
        int extensionStart = originalName == null ? -1 : originalName.lastIndexOf('.');
        String extension = extensionStart < 0 ? "" : originalName.substring(extensionStart).toLowerCase(Locale.ROOT);
        if (!EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Unsupported media file type");
        }

        Path targetDirectory = root.resolve(directory);
        Files.createDirectories(targetDirectory);
        String fileName = UUID.randomUUID() + extension;
        try (InputStream content = file.getInputStream()) {
            Files.copy(content, targetDirectory.resolve(fileName));
        }
        return "/" + directory + "/" + fileName;
    }
}
