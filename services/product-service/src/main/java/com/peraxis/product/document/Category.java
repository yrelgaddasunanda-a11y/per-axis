package com.peraxis.product.document;

import lombok.*;
import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.index.*;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * MongoDB document representing a product category.
 * Supports nested subcategories via parentId (adjacency list pattern).
 * Collection: "categories"
 */
@Document(collection = "categories")
@CompoundIndexes({
    @CompoundIndex(name = "idx_category_parent_active",   def = "{'parentId': 1, 'isActive': 1}"),
    @CompoundIndex(name = "idx_category_parent_sort",     def = "{'parentId': 1, 'sortOrder': 1}"),
    @CompoundIndex(name = "idx_category_featured_active", def = "{'isFeatured': 1, 'isActive': 1}"),
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Category {

    @Id
    private String id;

    private String name;

    @Indexed(unique = true)
    private String slug;

    private String description;

    /**
     * Null for top-level categories; set to parent's ID for subcategories.
     * Query pattern: db.categories.find({parentId: null}) → root categories.
     */
    @Indexed
    private String parentId;

    private CategoryImage image;

    private String icon;      // e.g. "shirt", "laptop" — maps to UI icon library key

    private boolean isActive;
    private boolean isFeatured;

    private int sortOrder;    // Manual sort for storefront display

    // ── SEO ──────────────────────────────────────────────
    private String seoTitle;
    private String seoDescription;

    /**
     * Denormalized counter updated asynchronously via Kafka event
     * whenever a product is published/archived in this category.
     */
    private int productCount;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    // ── Embedded ─────────────────────────────────────────

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CategoryImage {
        private String url;
        private String publicId;    // Cloudinary public_id
        private String altText;
    }
}
