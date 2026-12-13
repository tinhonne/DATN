package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CreateProductRequest(
    @NotBlank(message = "Tên sản phẩm không được để trống")
    @Size(max = 255, message = "Tên sản phẩm không được vượt quá 255 ký tự")
    String name,

    @PositiveOrZero(message = "Giá sản phẩm không được âm")
    @NotNull(message = "Giá sản phẩm không được để trống")
    BigDecimal price,

    @PositiveOrZero(message = "Số lượng không được âm")
    @NotNull(message = "Số lượng không được để trống")
    Integer quantity,

    @Size(max = 255, message = "Trạng thái sản phẩm không được vượt quá 255 ký tự")
    String status,

    @Size(max = 255, message = "Tình trạng sản phẩm không được vượt quá 255 ký tự")
    String itemStatus,

    @JsonProperty("id_product_type")
    @Positive(message = "Mã loại sản phẩm phải lớn hơn 0")
    Integer productTypeId,

    @JsonProperty("id_users")
    @Positive(message = "Mã người dùng phải lớn hơn 0")
    Integer userId,

    @Size(max = 500, message = "Đường dẫn ảnh sản phẩm không được vượt quá 500 ký tự")
    String image
) {}
