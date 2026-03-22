package com.peraxis.product.document;

import lombok.*;
import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.index.*;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * MongoDB document representing a product in the Peraxis catalog.
 * Collection: "products"
 */
@Document(collection = "products")
@CompoundIndexes({
    @CompoundIndex(name = "idx_product_category_status",     def = "{'categoryId': 1, 'status': 1}"),
    @CompoundIndex(name = "idx_product_brand_status",        def = "{'brandId': 1, 'status': 1}"),
    @CompoundIndex(name = "idx_product_featured_new",        def = "{'isFeatured': 1, 'isNewArrival': 1, 'status': 1}"),
    @CompoundIndex(name = "idx_product_sale_status",         def = "{'isOnSale': 1, 'status': 1}"),
    @CompoundIndex(name = "idx_product_rating_review",       def = "{'averageRating': -1, 'reviewCount': -1}"),
    @CompoundIndex(name = "idx_product_category_price",      def = "{'categoryId': 1, 'basePrice': 1, 'status': 1}"),
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Product {

    @Id
    private String id;

    // ── Identifiers ──────────────────────────────────────
    @Indexed(unique = true)
    private String name;

    @Indexed(unique = true)
    private String slug;

    @Indexed(unique = true)
    private String sku;

    // ── Content ──────────────────────────────────────────
    private String description;         // Full HTML description
    private String shortDescription;

    // ── Categories & Brand ───────────────────────────────
    @Indexed
    private String categoryId;

    @Indexed
    private String subcategoryId;

    @Indexed
    private String brandId;

    // ── Media ────────────────────────────────────────────
    @Builder.Default
    private List<ProductImage> images = new ArrayList<>();

    @Builder.Default
    private List<ProductVideo> videos = new ArrayList<>();

    // ── Variants ─────────────────────────────────────────
    @Builder.Default
    private List<ProductVariant> variants = new ArrayList<>();

    // ── Pricing ──────────────────────────────────────────
    private BigDecimal basePrice;
    private BigDecimal compareAtPrice;   // "was" price — shows discount %
    private BigDecimal costPrice;        // Admin-only, for margin reports

    private Double  taxRate;             // Percentage, e.g. 18.0 for 18% GST
    private boolean isTaxIncluded;       // Is tax already included in basePrice?

    // ── Metadata ─────────────────────────────────────────
    @Builder.Default
    private List<String> tags = new ArrayList<>();

    @Builder.Default
    private Map<String, String> attributes = Map.of(); // specs: {material: "cotton"}

    // ── SEO ──────────────────────────────────────────────
    private String seoTitle;
    private String seoDescription;
    private String seoKeywords;

    // ── Status flags ─────────────────────────────────────
    @Indexed
    private ProductStatus status;

    private boolean isFeatured;
    private boolean isNewArrival;
    private boolean isBestSeller;
    private boolean isOnSale;

    // ── Aggregated stock & engagement ────────────────────
    private Integer stock;         // Added to fix compilation
    private Integer lowStockThreshold; // Added to fix compilation
    private int    totalStock;    // Computed: sum of variant.stock
    private int    totalSold;
    private long   viewCount;
    private Double averageRating;
    private int    reviewCount;

    // ── Shipping ─────────────────────────────────────────
    private ShippingInfo shippingInfo;

    // ── Policies ─────────────────────────────────────────
    private String returnPolicy;
    private String warranty;

    // ── Timestamps ───────────────────────────────────────
    private Instant publishedAt;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    @CreatedBy
    private String createdBy;     // Admin user ID (PostgreSQL UUID)

    // ════════════════════════════════════════════════════
    //  ENUM
    // ════════════════════════════════════════════════════
    public enum ProductStatus {
        DRAFT, ACTIVE, ARCHIVED, OUT_OF_STOCK
    }

    // ════════════════════════════════════════════════════
    //  EMBEDDED DOCUMENTS
    // ════════════════════════════════════════════════════

    /**
     * A single image hosted on Cloudinary.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProductImage {
        private String  url;          // Cloudinary delivery URL
        private String  publicId;     // Cloudinary public_id (for transforms/deletion)
        private String  altText;
        private boolean isPrimary;
        private int     order;        // Sort order in gallery
    }

    /**
     * A product demo video hosted on Cloudinary or external CDN.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProductVideo {
        private String  url;
        private String  publicId;
        private String  thumbnail;    // Poster image URL
        private Integer duration;     // Seconds
    }

    /**
     * A purchasable variant of the product (e.g. "Red / XL").
     * Each variant has its own SKU, price, and stock.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProductVariant {
        private String id;            // Internal UUID generated at app layer
        private String name;          // Display name: "Red - XL"

        /**
         * Attribute map: {color: "Red", size: "XL", material: "Cotton"}.
         * Keys come from the category's configured attribute list.
         */
        @Builder.Default
        private Map<String, String> attributes = Map.of();

        private String     sku;
        private BigDecimal price;
        private BigDecimal compareAtPrice;  // Variant-level "was" price

        private int    stock;
        private int    lowStockThreshold;   // Alert threshold (default 5)

        @Builder.Default
        private List<String> images = new ArrayList<>();  // Cloudinary URLs

        private Double  weight;      // Grams
        private boolean isActive;
    }

    /**
     * Physical dimensions and shipping class for this product.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ShippingInfo {
        private Double weight;        // Grams
        private Double length;        // cm
        private Double width;         // cm
        private Double height;        // cm
        private boolean isFreeShipping;
        private ShippingClass shippingClass;

        public enum ShippingClass {
            STANDARD, EXPRESS, OVERNIGHT
        }
    }
}
