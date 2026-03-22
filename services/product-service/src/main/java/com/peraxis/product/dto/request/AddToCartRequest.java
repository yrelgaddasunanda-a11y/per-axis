package com.peraxis.product.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class AddToCartRequest {

    @NotBlank(message = "Product ID is required")
    private String productId;

    private String variantId;   // null for single-variant products

    @NotNull @Min(1) @Max(100)
    private Integer quantity;
}
