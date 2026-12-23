package com.goalguard.backend.service.upload;

import com.goalguard.backend.dto.response.UploadResponse;
import org.springframework.web.multipart.MultipartFile;

public interface UploadService {
    UploadResponse uploadImage(MultipartFile file);
}
