package com.goalguard.backend.dto.request.booking;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public final class UpdateProductRequest {
    @JsonProperty("name")
    @Pattern(regexp = "(?s).*\\S.*", message = "Tên sản phẩm không được chỉ chứa khoảng trắng")
    @Size(max = 255, message = "Tên sản phẩm không được vượt quá 255 ký tự")
    private String name;

    @JsonProperty("price")
    @PositiveOrZero(message = "Giá sản phẩm không được âm")
    private BigDecimal price;

    @JsonProperty("quantity")
    @PositiveOrZero(message = "Số lượng không được âm")
    private Integer quantity;

    @Size(max = 255, message = "Trạng thái sản phẩm không được vượt quá 255 ký tự")
    private String status;
    private boolean statusSupplied;

    @Size(max = 255, message = "Tình trạng sản phẩm không được vượt quá 255 ký tự")
    private String itemStatus;
    private boolean itemStatusSupplied;

    @Positive(message = "Mã loại sản phẩm phải lớn hơn 0")
    private Integer productTypeId;
    private boolean productTypeIdSupplied;

    @Positive(message = "Mã người dùng phải lớn hơn 0")
    private Integer userId;
    private boolean userIdSupplied;

    @Size(max = 500, message = "Đường dẫn ảnh sản phẩm không được vượt quá 500 ký tự")
    private String image;
    private boolean imageSupplied;

    public String name() {
        return name;
    }

    public BigDecimal price() {
        return price;
    }

    public Integer quantity() {
        return quantity;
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

    public String itemStatus() {
        return itemStatus;
    }

    @JsonSetter("itemStatus")
    public void setItemStatus(String itemStatus) {
        this.itemStatus = itemStatus;
        this.itemStatusSupplied = true;
    }

    public boolean hasItemStatus() {
        return itemStatusSupplied;
    }

    public Integer productTypeId() {
        return productTypeId;
    }

    @JsonSetter("id_product_type")
    public void setProductTypeId(Integer productTypeId) {
        this.productTypeId = productTypeId;
        this.productTypeIdSupplied = true;
    }

    public boolean hasProductTypeId() {
        return productTypeIdSupplied;
    }

    public Integer userId() {
        return userId;
    }

    @JsonSetter("id_user")
    public void setUserId(Integer userId) {
        this.userId = userId;
        this.userIdSupplied = true;
    }

    public boolean hasUserId() {
        return userIdSupplied;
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
}
