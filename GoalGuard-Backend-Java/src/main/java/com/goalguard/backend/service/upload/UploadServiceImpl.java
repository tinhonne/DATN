package com.goalguard.backend.service.upload;

import lombok.RequiredArgsConstructor;
import com.goalguard.backend.config.UploadProperties;
import com.goalguard.backend.dto.response.UploadResponse;
import com.goalguard.backend.exception.AppException;
import com.goalguard.backend.exception.error.UploadError;
import com.goalguard.backend.integration.firebase.FirebaseStorageClient;
import com.goalguard.backend.validator.ImageValidator;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class UploadServiceImpl implements UploadService {
    private final UploadProperties properties;
    private final ImageValidator validator;
    private final FirebaseStorageClient firebase;

    @Override
    public UploadResponse uploadImage(MultipartFile file) {
        long deadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(properties.timeoutMs());
        if (file == null || file.isEmpty()) {
            throw new AppException(UploadError.UPLOAD_FILE_REQUIRED);
        }
        if (file.getSize() > properties.maxFileSize().toBytes()) {
            throw new AppException(UploadError.UPLOAD_FILE_TOO_LARGE);
        }
        try {
            byte[] bytes = file.getBytes();
            String mime = validator.validate(file.getOriginalFilename(), file.getContentType(), bytes);
            String extension = mime.substring("image/".length());
            String objectName = "uploads/" + UUID.randomUUID() + "." + extension;
            return new UploadResponse(firebase.upload(objectName, mime, bytes, deadlineNanos));
        } catch (IOException exception) {
            throw new AppException(UploadError.UPLOAD_INVALID_IMAGE);
        }
    }
}
