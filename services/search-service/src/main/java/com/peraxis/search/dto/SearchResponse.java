package com.peraxis.search.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * Typed response wrapper from Meilisearch search API.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class SearchResponse {
    private List<ProductDocument>       hits;
    private long                        totalHits;
    private int                         page;
    private int                         totalPages;
    private long                        processingTimeMs;
    private Map<String, Map<String, Long>> facetDistribution;  // e.g., { "brand": { "Nike": 5 } }
    private Map<String, Object>         facetStats;             // price min/max

    // Convenience fields computed server-side
    private String  query;
    private int     hitsPerPage;
}
