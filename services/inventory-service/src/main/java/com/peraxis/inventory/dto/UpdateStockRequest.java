package com.peraxis.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateStockRequest {

    @NotBlank
    private String productId;

    private String variantId;    // null = base product

    @NotNull
    @Min(value = 0, message = "Stock cannot be negative")
    private Integer quantity;    // new absolute quantity

    private String note;         // reason for adjustment

    private String warehouseLocation;

    @Min(0)
    private Integer lowStockThreshold;
}
