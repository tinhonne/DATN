package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public final class UpdateCourtRequest {
    @JsonProperty("name")
    @Pattern(regexp = "(?s).*\\S.*", message = "Tên sân không được chỉ chứa khoảng trắng")
    @Size(max = 255, message = "Tên sân không được vượt quá 255 ký tự")
    private String name;

    @JsonProperty("id_areas")
    @Positive(message = "Mã khu vực phải lớn hơn 0")
    private Integer areaId;

    @JsonProperty("id_field_types")
    @Positive(message = "Mã loại sân phải lớn hơn 0")
    private Integer fieldTypeId;

    @Positive(message = "Mã người dùng phải lớn hơn 0")
    private Integer userId;
    private boolean userIdSupplied;

    @Size(max = 255, message = "Trạng thái sân không được vượt quá 255 ký tự")
    private String status;
    private boolean statusSupplied;

    @PositiveOrZero(message = "Giá sân không được âm")
    private BigDecimal price;
    private boolean priceSupplied;

    @Size(max = 500, message = "Đường dẫn ảnh sân không được vượt quá 500 ký tự")
    private String image;
    private boolean imageSupplied;

    private String description;
    private boolean descriptionSupplied;

    @JsonProperty("approval_status")
    @Pattern(regexp = "(?s).*\\S.*", message = "Trạng thái duyệt không được chỉ chứa khoảng trắng")
    @Size(max = 255, message = "Trạng thái duyệt không được vượt quá 255 ký tự")
    private String approvalStatus;

    public String name() {
        return name;
    }

    public Integer areaId() {
        return areaId;
    }

    public Integer fieldTypeId() {
        return fieldTypeId;
    }

    public Integer userId() {
        return userId;
    }

    @JsonSetter("id_users")
    public void setUserId(Integer userId) {
        this.userId = userId;
        this.userIdSupplied = true;
    }

    public boolean hasUserId() {
        return userIdSupplied;
    }

    public String status() {
        return status;
    }

    @JsonSetter("status")
    public void setStatus(String status) {
        this.status = status;
        this.statusSupplied = true;
    }

    public boolean hasStatus() {
        return statusSupplied;
    }

    public BigDecimal price() {
        return price;
    }

    @JsonSetter("price")
    public void setPrice(BigDecimal price) {
        this.price = price;
        this.priceSupplied = true;
    }

    public boolean hasPrice() {
        return priceSupplied;
    }

    public String image() {
        return image;
    }

    @JsonSetter("image")
    public void setImage(String image) {
        this.image = image;
        this.imageSupplied = true;
    }

    public boolean hasImage() {
        return imageSupplied;
    }

    public String description() {
        return description;
    }

    @JsonSetter("description")
    public void setDescription(String description) {
        this.description = description;
        this.descriptionSupplied = true;
    }

    public boolean hasDescription() {
        return descriptionSupplied;
    }

    public String approvalStatus() {
        return approvalStatus;
    }
}
