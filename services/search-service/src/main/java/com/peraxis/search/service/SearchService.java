package com.peraxis.search.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.peraxis.search.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.math.BigDecimal;
import java.util.*;

/**
 * Core service for all Meilisearch interactions:
 *  - CRUD on the products index
 *  - Full-text search with rich filtering, sorting, facets
 *  - Autocomplete suggestions
 *  - Facet computation for sidebar filters
 *  - Admin reindex from product-service
 */
@Slf4j
@Service
public class SearchService {

    private final WebClient meilisearchClient;
    private final WebClient productServiceClient;

    public SearchService(
            @Qualifier("meilisearchWebClient") WebClient meilisearchClient,
            @Qualifier("productServiceWebClient") WebClient productServiceClient) {
        this.meilisearchClient = meilisearchClient;
        this.productServiceClient = productServiceClient;
    }

    @Value("${meilisearch.indexes.products:products}")
    private String productsIndex;

    @Value("${meilisearch.suggestions-limit:5}")
    private int suggestionsLimit;

    @Value("${meilisearch.default-page-size:20}")
    private int defaultPageSize;

    // ── Indexing ──────────────────────────────────────────

    public void indexProduct(ProductDocument doc) {
        meilisearchClient.post()
            .uri("/indexes/{index}/documents", productsIndex)
            .bodyValue(List.of(doc))
            .retrieve()
            .bodyToMono(Map.class)
            .doOnSuccess(r -> log.debug("Indexed product: {}", doc.getId()))
            .doOnError(e -> log.error("Failed to index product {}: {}", doc.getId(), e.getMessage()))
            .onErrorComplete()
            .subscribe();
    }

    public void updateProductIndex(ProductDocument doc) {
        // PUT replaces the document
        meilisearchClient.put()
            .uri("/indexes/{index}/documents", productsIndex)
            .bodyValue(List.of(doc))
            .retrieve()
            .bodyToMono(Map.class)
            .doOnSuccess(r -> log.debug("Updated product index: {}", doc.getId()))
            .doOnError(e -> log.error("Failed to update product {}: {}", doc.getId(), e.getMessage()))
            .onErrorComplete()
            .subscribe();
    }

    public void deleteProductIndex(String productId) {
        meilisearchClient.delete()
            .uri("/indexes/{index}/documents/{id}", productsIndex, productId)
            .retrieve()
            .bodyToMono(Map.class)
            .doOnSuccess(r -> log.debug("Deleted product from index: {}", productId))
            .doOnError(e -> log.error("Failed to delete product {}: {}", productId, e.getMessage()))
            .onErrorComplete()
            .subscribe();
    }

    // ── Search ────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    public SearchResponse search(SearchRequest req) {
        Map<String, Object> body = buildSearchBody(req);

        Map<String, Object> raw = meilisearchClient.post()
            .uri("/indexes/{index}/search", productsIndex)
            .bodyValue(body)
            .retrieve()
            .bodyToMono(Map.class)
            .doOnError(e -> log.error("Meilisearch search error: {}", e.getMessage()))
            .onErrorReturn(Map.of("hits", List.of(), "totalHits", 0, "processingTimeMs", 0))
            .block();

        return mapToSearchResponse(raw, req);
    }

    // ── Autocomplete Suggestions ──────────────────────────

    @SuppressWarnings("unchecked")
    public List<String> searchSuggestions(String query) {
        if (query == null || query.isBlank()) return List.of();

        Map<String, Object> body = Map.of(
            "q",                  query,
            "limit",              suggestionsLimit,
            "attributesToRetrieve", List.of("name", "brand"),
            "attributesToHighlight", List.of("name"),
            "cropLength",         50
        );

        Map<String, Object> raw = meilisearchClient.post()
            .uri("/indexes/{index}/search", productsIndex)
            .bodyValue(body)
            .retrieve()
            .bodyToMono(Map.class)
            .onErrorReturn(Map.of("hits", List.of()))
            .block();

        List<Map<String, Object>> hits = (List<Map<String, Object>>) raw.getOrDefault("hits", List.of());
        // Return unique product names preserving order
        return hits.stream()
            .map(h -> (String) h.get("name"))
            .filter(Objects::nonNull)
            .distinct()
            .toList();
    }

    // ── Facets for sidebar ────────────────────────────────

    @SuppressWarnings("unchecked")
    public Map<String, Object> getFacets(String categoryId) {
        String filter = categoryId != null && !categoryId.isBlank()
            ? "categoryId = \"" + categoryId + "\""
            : null;

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("q",      "");
        body.put("limit",  0);   // we only want facets, not hits
        body.put("facets", List.of("brand", "brandId", "tags", "isOnSale", "isFeatured"));
        body.put("facetStats",    Map.of("basePrice", Map.of(), "averageRating", Map.of()));
        if (filter != null) body.put("filter", filter);

        Map<String, Object> raw = meilisearchClient.post()
            .uri("/indexes/{index}/search", productsIndex)
            .bodyValue(body)
            .retrieve()
            .bodyToMono(Map.class)
            .onErrorReturn(Map.of())
            .block();

        return Map.of(
            "facetDistribution", raw.getOrDefault("facetDistribution", Map.of()),
            "facetStats",        raw.getOrDefault("facetStats", Map.of())
        );
    }

    // ── Admin reindex (fetch all from product-service) ────

    @SuppressWarnings("unchecked")
    public Map<String, Object> reindexAll() {
        log.info("Starting full reindex of products...");
        int page = 0, pageSize = 200, total = 0;
        boolean hasMore = true;

        while (hasMore) {
            List<ProductDocument> batch;
            try {
                // Calls product-service internal endpoint for admin reindex
                Map<String, Object> res = productServiceClient.get()
                    .uri(u -> u.path("/api/internal/products")
                        .queryParam("page", page)
                        .queryParam("size", pageSize)
                        .build())
                    .retrieve()
                    .bodyToMono(Map.class)
                    .onErrorReturn(Map.of("content", List.of()))
                    .block();

                List<Map<String, Object>> content = (List<Map<String, Object>>)
                    res.getOrDefault("content", List.of());
                batch = content.stream()
                    .map(this::mapToProductDocument)
                    .toList();
                hasMore = batch.size() == pageSize;
            } catch (Exception e) {
                log.error("Reindex fetch error at page {}: {}", page, e.getMessage());
                break;
            }

            if (!batch.isEmpty()) {
                meilisearchClient.post()
                    .uri("/indexes/{index}/documents", productsIndex)
                    .bodyValue(batch)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .onErrorComplete()
                    .block();
                total += batch.size();
                log.info("Reindex progress: {} products indexed", total);
            }
        }

        log.info("Reindex complete: {} products indexed", total);
        return Map.of("indexedCount", total, "status", "complete");
    }

    // ── Internal helpers ──────────────────────────────────

    private Map<String, Object> buildSearchBody(SearchRequest req) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("q",                req.getQuery() != null ? req.getQuery() : "");
        body.put("hitsPerPage",      Math.min(req.getPageSize(), defaultPageSize));
        body.put("page",             req.getPage() + 1);  // Meilisearch pages are 1-indexed
        body.put("attributesToRetrieve", List.of("*"));

        // ── Filters ────────────────────────────────────────
        List<String> filters = buildFilters(req);
        if (!filters.isEmpty()) body.put("filter", String.join(" AND ", filters));

        // ── Sorting ────────────────────────────────────────
        String sort = buildSort(req.getSort());
        if (sort != null) body.put("sort", List.of(sort));

        // ── Facets ─────────────────────────────────────────
        if (req.getFacets() != null && !req.getFacets().isBlank()) {
            List<String> facetList = Arrays.stream(req.getFacets().split(","))
                .map(String::trim).filter(f -> !f.isBlank()).toList();
            if (!facetList.isEmpty()) {
                body.put("facets", facetList);
            }
        } else {
            // Always compute brand/tags facets for sidebar
            body.put("facets", List.of("brand", "brandId", "tags", "isOnSale"));
        }

        body.put("facetStats", Map.of("basePrice", Map.of(), "salePrice", Map.of()));
        return body;
    }

    private List<String> buildFilters(SearchRequest req) {
        List<String> filters = new ArrayList<>();
        filters.add("status = \"ACTIVE\""); // always include only active products

        if (req.getCategory() != null)
            filters.add("categoryId = \"" + req.getCategory() + "\"");
        if (req.getBrand() != null)
            filters.add("brandId = \"" + req.getBrand() + "\"");
        if (req.getMinPrice() != null)
            filters.add("basePrice >= " + req.getMinPrice());
        if (req.getMaxPrice() != null)
            filters.add("basePrice <= " + req.getMaxPrice());
        if (req.getMinRating() != null)
            filters.add("averageRating >= " + req.getMinRating());
        if (Boolean.TRUE.equals(req.getInStock()))
            filters.add("inStock = true");
        if (Boolean.TRUE.equals(req.getIsFeatured()))
            filters.add("isFeatured = true");
        if (Boolean.TRUE.equals(req.getIsOnSale()))
            filters.add("isOnSale = true");
        if (req.getTags() != null && !req.getTags().isEmpty()) {
            // Multiple tags → OR condition
            String tagFilter = req.getTags().stream()
                .map(t -> "tags = \"" + t + "\"")
                .reduce((a, b) -> a + " OR " + b).orElse("");
            if (!tagFilter.isBlank()) filters.add("(" + tagFilter + ")");
        }
        return filters;
    }

    private String buildSort(String sort) {
        if (sort == null) return "createdAt:desc";
        return switch (sort) {
            case "price_asc"   -> "basePrice:asc";
            case "price_desc"  -> "basePrice:desc";
            case "newest"      -> "createdAt:desc";
            case "best_seller" -> "totalSold:desc";
            case "most_viewed" -> "viewCount:desc";
            case "top_rated"   -> "averageRating:desc";
            default            -> "createdAt:desc";
        };
    }

    @SuppressWarnings("unchecked")
    private SearchResponse mapToSearchResponse(Map<String, Object> raw, SearchRequest req) {
        SearchResponse resp = new SearchResponse();

        List<Map<String, Object>> rawHits = (List<Map<String, Object>>) raw.getOrDefault("hits", List.of());
        ObjectMapper om = new ObjectMapper();
        resp.setHits(rawHits.stream()
            .map(h -> om.convertValue(h, ProductDocument.class))
            .toList());

        resp.setTotalHits(((Number) raw.getOrDefault("totalHits", 0)).longValue());
        resp.setPage(req.getPage());
        resp.setHitsPerPage(req.getPageSize());
        int pageSize = req.getPageSize() > 0 ? req.getPageSize() : 1;
        resp.setTotalPages((int) Math.ceil((double) resp.getTotalHits() / pageSize));
        resp.setProcessingTimeMs(((Number) raw.getOrDefault("processingTimeMs", 0)).longValue());
        resp.setFacetDistribution((Map<String, Map<String, Long>>) raw.getOrDefault("facetDistribution", Map.of()));
        resp.setFacetStats((Map<String, Object>) raw.getOrDefault("facetStats", Map.of()));
        resp.setQuery(req.getQuery());
        return resp;
    }

    @SuppressWarnings("unchecked")
    private ProductDocument mapToProductDocument(Map<String, Object> m) {
        ProductDocument doc = new ProductDocument();
        doc.setId((String) m.get("id"));
        doc.setName((String) m.get("name"));
        doc.setSlug((String) m.get("slug"));
        doc.setShortDescription((String) m.get("shortDescription"));
        doc.setSku((String) m.get("sku"));
        doc.setCategoryId((String) m.get("categoryId"));
        doc.setCategoryName((String) m.getOrDefault("categoryName", ""));
        doc.setSubcategoryId((String) m.get("subcategoryId"));
        doc.setBrandId((String) m.get("brandId"));
        doc.setBrand((String) m.getOrDefault("brand", ""));
        if (m.get("basePrice") != null) doc.setBasePrice(new BigDecimal(m.get("basePrice").toString()));
        if (m.get("salePrice") != null) doc.setSalePrice(new BigDecimal(m.get("salePrice").toString()));
        doc.setPrimaryImageUrl((String) m.get("primaryImageUrl"));
        doc.setAverageRating(((Number) m.getOrDefault("averageRating", 0)).doubleValue());
        doc.setTotalReviews(((Number) m.getOrDefault("totalReviews", 0)).intValue());
        doc.setTotalSold(((Number) m.getOrDefault("totalSold", 0)).intValue());
        doc.setViewCount(((Number) m.getOrDefault("viewCount", 0)).intValue());
        doc.setFeatured(Boolean.TRUE.equals(m.get("isFeatured")));
        doc.setOnSale(Boolean.TRUE.equals(m.get("isOnSale")));
        doc.setInStock(Boolean.TRUE.equals(m.getOrDefault("inStock", true)));
        doc.setTags((List<String>) m.getOrDefault("tags", List.of()));
        doc.setStatus((String) m.getOrDefault("status", "ACTIVE"));
        doc.setCreatedAt(((Number) m.getOrDefault("createdAt", System.currentTimeMillis())).longValue());
        return doc;
    }
}
