package com.peraxis.search.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;

/**
 * On application startup, creates/updates Meilisearch indexes with optimal settings:
 * - searchableAttributes (in priority order)
 * - filterableAttributes (for faceting and filtering)
 * - sortableAttributes
 * - rankingRules
 * - typoTolerance
 */
@Slf4j
@Component
public class MeilisearchIndexInitializer {

    private final WebClient client;

    @Value("${meilisearch.indexes.products:products}")
    private String productsIndex;

    public MeilisearchIndexInitializer(
        @Qualifier("meilisearchWebClient") WebClient client) {
        this.client = client;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void initializeIndexes() {
        log.info("Initializing Meilisearch indexes...");
        createProductsIndex();
        configureProductsSettings();
    }

    // ── Create index (idempotent) ─────────────────────────

    private void createProductsIndex() {
        client.post()
            .uri("/indexes")
            .bodyValue(Map.of("uid", productsIndex, "primaryKey", "id"))
            .retrieve()
            .bodyToMono(Map.class)
            .doOnSuccess(r -> log.info("Products index created/confirmed: {}", productsIndex))
            .doOnError(e -> log.debug("Products index may already exist (this is fine): {}", e.getMessage()))
            .onErrorComplete()  // index already exists → 409 → ok
            .block();
    }

    // ── Configure settings ────────────────────────────────

    private void configureProductsSettings() {
        Map<String, Object> settings = Map.of(
            "searchableAttributes", List.of(
                "name",                // highest priority
                "brand",
                "category",
                "categoryName",
                "tags",
                "shortDescription",
                "sku",
                "description"
            ),
            "filterableAttributes", List.of(
                "categoryId",
                "subcategoryId",
                "brandId",
                "brand",
                "status",
                "isFeatured",
                "isOnSale",
                "inStock",
                "tags",
                "averageRating",
                "basePrice",
                "salePrice"
            ),
            "sortableAttributes", List.of(
                "basePrice",
                "salePrice",
                "averageRating",
                "totalSold",
                "viewCount",
                "createdAt",
                "totalReviews"
            ),
            "rankingRules", List.of(
                "words",
                "typo",
                "proximity",
                "attribute",
                "sort",
                "exactness"
            ),
            "typoTolerance", Map.of(
                "enabled", true,
                "minWordSizeForTypos", Map.of(
                    "oneTypo",  4,
                    "twoTypos", 8
                )
            ),
            "pagination", Map.of(
                "maxTotalHits", 10000
            ),
            "faceting", Map.of(
                "maxValuesPerFacet", 100,
                "sortFacetValuesBy", Map.of("*", "count")
            )
        );

        client.patch()
            .uri("/indexes/{index}/settings", productsIndex)
            .bodyValue(settings)
            .retrieve()
            .bodyToMono(Map.class)
            .doOnSuccess(r -> log.info("Products index settings configured successfully"))
            .doOnError(e -> log.error("Failed to configure products index settings: {}", e.getMessage()))
            .onErrorComplete()
            .block();
    }
}
