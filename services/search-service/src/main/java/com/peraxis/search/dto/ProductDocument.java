package com.peraxis.search.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Typed hits returned from Meilisearch — represents an indexed product document.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ProductDocument {
    private String      id;
    private String      name;
    private String      slug;
    private String      shortDescription;
    private String      sku;
    private String      categoryId;
    private String      categoryName;
    private String      subcategoryId;
    private String      brandId;
    private String      brand;
    private BigDecimal  basePrice;
    private BigDecimal  salePrice;
    private String      primaryImageUrl;
    private double      averageRating;
    private int         totalReviews;
    private int         totalSold;
    private int         viewCount;
    private boolean     isFeatured;
    private boolean     isOnSale;
    private boolean     inStock;
    private int         stockQuantity;
    private List<String> tags;
    private String      status;
    private long        createdAt;   // epoch millis for Meilisearch sorting
}
