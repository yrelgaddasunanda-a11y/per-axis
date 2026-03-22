package com.peraxis.product.document;

import lombok.*;
import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.index.*;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * MongoDB document representing a user's saved wishlist.
 * Collection: "wishlists"
 *
 * One wishlist per authenticated user (enforced by unique index on userId).
 * Items are embedded for single-document reads.
 */
@Document(collection = "wishlists")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Wishlist {

    @Id
    private String id;

    @Indexed(unique = true)
    private String userId;   // PostgreSQL users.id (UUID as String)

    @Builder.Default
    private List<WishlistItem> items = new ArrayList<>();

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    // ════════════════════════════════════════════════════
    //  EMBEDDED: WishlistItem
    // ════════════════════════════════════════════════════

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WishlistItem {
        private String productId;
        private String variantId;   // Null if no specific variant was selected
        private Instant addedAt;
        private String  note;       // Optional personal note from the user
    }
}
