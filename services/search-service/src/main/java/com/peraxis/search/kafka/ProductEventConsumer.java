package com.peraxis.search.kafka;

import com.peraxis.search.dto.ProductDocument;
import com.peraxis.search.service.SearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Syncs Meilisearch product index in response to product lifecycle events.
 * Listens to:
 *  - product.created  → add to index
 *  - product.updated  → update in index
 *  - product.deleted  → remove from index
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductEventConsumer {

    private final SearchService searchService;

    @KafkaListener(topics = "${app.kafka.topics.product-created}", groupId = "search-service")
    public void onProductCreated(@Payload Map<String, Object> event) {
        try {
            ProductDocument doc = mapToDocument(event);
            searchService.indexProduct(doc);
            log.info("Indexed new product: {}", doc.getId());
        } catch (Exception e) {
            log.error("Failed to index product on product.created: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "${app.kafka.topics.product-updated}", groupId = "search-service")
    public void onProductUpdated(@Payload Map<String, Object> event) {
        try {
            ProductDocument doc = mapToDocument(event);
            searchService.updateProductIndex(doc);
            log.info("Updated product index: {}", doc.getId());
        } catch (Exception e) {
            log.error("Failed to update product index on product.updated: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(topics = "${app.kafka.topics.product-deleted}", groupId = "search-service")
    public void onProductDeleted(@Payload Map<String, Object> event) {
        try {
            String productId = (String) event.get("productId");
            if (productId == null) productId = (String) event.get("id");
            if (productId != null) {
                searchService.deleteProductIndex(productId);
                log.info("Removed product from index: {}", productId);
            }
        } catch (Exception e) {
            log.error("Failed to remove product from index on product.deleted: {}", e.getMessage(), e);
        }
    }

    @SuppressWarnings("unchecked")
    private ProductDocument mapToDocument(Map<String, Object> m) {
        ProductDocument doc = new ProductDocument();
        doc.setId(getStr(m, "id", getStr(m, "productId", null)));
        doc.setName(getStr(m, "name", ""));
        doc.setSlug(getStr(m, "slug", ""));
        doc.setShortDescription(getStr(m, "shortDescription", ""));
        doc.setSku(getStr(m, "sku", ""));
        doc.setCategoryId(getStr(m, "categoryId", null));
        doc.setCategoryName(getStr(m, "categoryName", ""));
        doc.setSubcategoryId(getStr(m, "subcategoryId", null));
        doc.setBrandId(getStr(m, "brandId", null));
        doc.setBrand(getStr(m, "brand", ""));
        if (m.get("basePrice") != null) doc.setBasePrice(new BigDecimal(m.get("basePrice").toString()));
        if (m.get("salePrice") != null) doc.setSalePrice(new BigDecimal(m.get("salePrice").toString()));
        doc.setPrimaryImageUrl(getStr(m, "primaryImageUrl", null));
        doc.setAverageRating(((Number) m.getOrDefault("averageRating", 0)).doubleValue());
        doc.setTotalReviews(((Number) m.getOrDefault("totalReviews", 0)).intValue());
        doc.setTotalSold(((Number) m.getOrDefault("totalSold", 0)).intValue());
        doc.setViewCount(((Number) m.getOrDefault("viewCount", 0)).intValue());
        doc.setFeatured(Boolean.TRUE.equals(m.get("isFeatured")));
        doc.setOnSale(Boolean.TRUE.equals(m.get("isOnSale")));
        doc.setInStock(Boolean.TRUE.equals(m.getOrDefault("inStock", true)));
        doc.setStockQuantity(((Number) m.getOrDefault("stockQuantity", 0)).intValue());
        doc.setTags((List<String>) m.getOrDefault("tags", List.of()));
        doc.setStatus(getStr(m, "status", "ACTIVE"));
        doc.setCreatedAt(((Number) m.getOrDefault("createdAt", System.currentTimeMillis())).longValue());
        return doc;
    }

    private String getStr(Map<String, Object> m, String key, String def) {
        Object v = m.get(key);
        return v != null ? v.toString() : def;
    }
}
