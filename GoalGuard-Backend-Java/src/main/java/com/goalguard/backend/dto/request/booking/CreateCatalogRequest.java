package com.goalguard.backend.dto.request.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateCatalogRequest(
    @Pattern(regexp = "(?s).*\\S.*", message = "Tên danh mục không được chỉ chứa khoảng trắng")
    @Size(max = 255, message = "Tên danh mục không được vượt quá 255 ký tự")
    String name,

    @Pattern(regexp = "(?s).*\\S.*", message = "Tên loại sân không được chỉ chứa khoảng trắng")
    @Size(max = 255, message = "Tên loại sân không được vượt quá 255 ký tự")
    String type,

    @NotBlank(message = "Trạng thái danh mục không được để trống")
    @Size(max = 255, message = "Trạng thái danh mục không được vượt quá 255 ký tự")
    String status
) {}
