package com.peraxis.product.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * HTTP client for Meilisearch — used to index/search products.
 * Meilisearch is schema-free: just POST the document and it's searchable.
 */
@Slf4j
@Service
public class MeilisearchService {

    private final RestTemplate restTemplate;

    @Value("${meilisearch.host}")    private String host;
    @Value("${meilisearch.api-key}") private String apiKey;
    @Value("${meilisearch.index.products}") private String productsIndex;

    public MeilisearchService() {
        this.restTemplate = new RestTemplate();
    }

    /** Index or update a product document. */
    public void indexProduct(Map<String, Object> doc) {
        String url = host + "/indexes/" + productsIndex + "/documents";
        try {
            HttpEntity<List<Map<String, Object>>> req = new HttpEntity<>(List.of(doc), headers());
            restTemplate.exchange(url, HttpMethod.POST, req, String.class);
        } catch (Exception e) {
            log.error("Meilisearch index failed: {}", e.getMessage());
        }
    }

    /** Delete a product from the index. */
    public void deleteProduct(String productId) {
        String url = host + "/indexes/" + productsIndex + "/documents/" + productId;
        try {
            restTemplate.exchange(url, HttpMethod.DELETE, new HttpEntity<>(headers()), String.class);
        } catch (Exception e) {
            log.error("Meilisearch delete failed for {}: {}", productId, e.getMessage());
        }
    }

    /** Full-text search with optional filters. Returns raw Meilisearch response as a Map. */
    public Map<?, ?> search(String query, Map<String, Object> filters, int offset, int limit) {
        String url = host + "/indexes/" + productsIndex + "/search";

        Map<String, Object> body = new HashMap<>();
        body.put("q",      query);
        body.put("offset", offset);
        body.put("limit",  limit);

        if (filters != null && !filters.isEmpty()) {
            // Convert filters map to Meilisearch filter expressions
            StringBuilder filterStr = new StringBuilder();
            filters.forEach((k, v) -> {
                if (filterStr.length() > 0) filterStr.append(" AND ");
                filterStr.append(k).append(" = ").append(v instanceof String ? "\"" + v + "\"" : v);
            });
            body.put("filter", filterStr.toString());
        }

        try {
            HttpEntity<Map<String, Object>> req = new HttpEntity<>(body, headers());
            ResponseEntity<Map> resp = restTemplate.exchange(url, HttpMethod.POST, req, Map.class);
            return resp.getBody();
        } catch (Exception e) {
            log.error("Meilisearch search failed: {}", e.getMessage());
            return Map.of("hits", List.of(), "totalHits", 0);
        }
    }

    /** Configure searchable/filterable attributes (run once during startup or migration). */
    public void configureIndex() {
        updateSettings("/indexes/" + productsIndex + "/settings/searchable-attributes",
            List.of("name", "description", "shortDescription", "tags", "categoryId", "brandId"));
        updateSettings("/indexes/" + productsIndex + "/settings/filterable-attributes",
            List.of("categoryId", "brandId", "status", "isFeatured", "isOnSale", "tags", "basePrice", "averageRating"));
        updateSettings("/indexes/" + productsIndex + "/settings/sortable-attributes",
            List.of("basePrice", "averageRating", "reviewCount", "createdAt"));
    }

    private void updateSettings(String path, Object value) {
        try {
            restTemplate.exchange(host + path, HttpMethod.PUT,
                new HttpEntity<>(value, headers()), String.class);
        } catch (Exception e) {
            log.warn("Meilisearch settings update failed {}: {}", path, e.getMessage());
        }
    }

    private HttpHeaders headers() {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        if (apiKey != null && !apiKey.isBlank()) {
            h.set("Authorization", "Bearer " + apiKey);
        }
        return h;
    }
}
