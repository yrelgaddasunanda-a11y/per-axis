package com.peraxis.product.document;

import lombok.*;
import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.index.*;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * MongoDB document representing a product brand.
 * Collection: "brands"
 */
@Document(collection = "brands")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Brand {

    @Id
    private String id;

    @Indexed
    private String name;

    @Indexed(unique = true)
    private String slug;

    private String description;

    private BrandLogo logo;

    private String website;

    @Indexed
    private boolean isActive;

    private boolean isFeatured;

    /**
     * Denormalized counter — updated via Kafka when products are published.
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
    public static class BrandLogo {
        private String url;
        private String publicId;     // Cloudinary public_id
        private String altText;
    }
}
