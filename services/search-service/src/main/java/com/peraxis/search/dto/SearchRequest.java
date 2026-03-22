package com.peraxis.search.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

/**
 * Search request from the frontend — maps to Meilisearch query params.
 */
@Data
public class SearchRequest {

    private String  query      = "";
    private String  category;       // categoryId filter
    private String  brand;          // brandId filter
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Double  minRating;
    private List<String> tags;
    private Boolean inStock;
    private Boolean isFeatured;
    private Boolean isOnSale;

    /**
     * Sort options:
     * price_asc, price_desc, newest, best_seller, most_viewed, top_rated
     */
    private String  sort = "newest";

    private int page     = 0;
    private int pageSize = 20;

    /** Optional: comma-separated facets to compute (e.g., "brand,category,tags") */
    private String  facets;

    /** Session/user for analytics tracking */
    private String  sessionId;
}
