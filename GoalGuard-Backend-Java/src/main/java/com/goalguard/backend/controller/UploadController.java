package com.goalguard.backend.controller;

import com.goalguard.backend.base.response.BaseResponse;

import lombok.RequiredArgsConstructor;
import com.goalguard.backend.config.ApiRoutes;
import com.goalguard.backend.dto.response.UploadResponse;
import com.goalguard.backend.service.upload.UploadService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
public class UploadController {
    private final UploadService uploadService;

    @PostMapping(value = ApiRoutes.UPLOAD_IMAGE, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BaseResponse<UploadResponse> uploadImage(@RequestPart("file") MultipartFile file) {
        return BaseResponse.success(uploadService.uploadImage(file));
    }
}
