package com.peraxis.product.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
public class CreateProductRequest {

    @NotBlank(message = "Product name is required")
    @Size(min = 3, max = 300)
    private String name;

    @NotBlank(message = "Description is required")
    private String description;

    private String shortDescription;

    @NotBlank(message = "Category ID is required")
    private String categoryId;

    private String subcategoryId;

    @NotBlank(message = "Brand ID is required")
    private String brandId;

    @NotNull @DecimalMin("0.0")
    private BigDecimal basePrice;

    private BigDecimal compareAtPrice;

    @NotNull @Min(0)
    private Integer stock;

    private Integer lowStockThreshold = 5;

    private List<String> tags;

    /** Variant definitions — if null/empty, product is treated as single-variant. */
    private List<VariantRequest> variants;

    private Map<String, Object> specifications;

    private boolean isFeatured;
    private boolean isNewArrival;

    @Data
    public static class VariantRequest {
        private String name;
        private Map<String, String> attributes;  // {color:"Red", size:"XL"}
        private String  sku;
        private BigDecimal price;
        private BigDecimal compareAtPrice;
        private int     stock;
    }
}
