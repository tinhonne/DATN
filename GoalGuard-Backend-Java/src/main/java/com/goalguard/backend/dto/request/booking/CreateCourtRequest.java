package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CreateCourtRequest(
    @NotBlank(message = "Tên sân không được để trống")
    @Size(max = 255, message = "Tên sân không được vượt quá 255 ký tự")
    String name,

    @JsonProperty("id_areas")
    @Positive(message = "Mã khu vực phải lớn hơn 0")
    @NotNull(message = "Mã khu vực không được để trống")
    Integer areaId,

    @JsonProperty("id_field_types")
    @Positive(message = "Mã loại sân phải lớn hơn 0")
    @NotNull(message = "Mã loại sân không được để trống")
    Integer fieldTypeId,

    @JsonProperty("id_users")
    @Positive(message = "Mã người dùng phải lớn hơn 0")
    Integer userId,

    @Size(max = 255, message = "Trạng thái sân không được vượt quá 255 ký tự")
    String status,

    @PositiveOrZero(message = "Giá sân không được âm")
    BigDecimal price,

    @Size(max = 500, message = "Đường dẫn ảnh sân không được vượt quá 500 ký tự")
    String image,

    String description
) {}
