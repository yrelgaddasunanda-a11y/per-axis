package com.peraxis.product.document;

import lombok.*;
import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.index.*;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * MongoDB document representing a customer review on a product.
 * Collection: "reviews"
 *
 * Design notes:
 *  - Stored in MongoDB (not PostgreSQL) so we can embed free-text and images
 *    without a rigid schema and query them efficiently per product.
 *  - userId references a PostgreSQL UUID — joins happen at the application layer.
 *  - Approved reviews contribute to Product.averageRating and Product.reviewCount,
 *    which are updated asynchronously via a Kafka consumer.
 */
@Document(collection = "reviews")
@CompoundIndexes({
    @CompoundIndex(name = "idx_review_product_approved",
                   def = "{'productId': 1, 'isApproved': 1, 'createdAt': -1}"),
    @CompoundIndex(name = "idx_review_user_product",
                   def = "{'userId': 1, 'productId': 1}",
                   unique = true),     // One review per user per product
    @CompoundIndex(name = "idx_review_product_rating",
                   def = "{'productId': 1, 'rating': -1, 'isApproved': 1}"),
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Review {

    @Id
    private String id;

    // ── References ───────────────────────────────────────
    @Indexed
    private String productId;   // MongoDB Product._id

    @Indexed
    private String userId;      // PostgreSQL users.id (UUID as String)

    // ── Denormalized user info (snapshot at review time) ──
    private String userName;
    private String userAvatar;

    // ── Review content ───────────────────────────────────
    private int    rating;      // 1–5 (enforced by @Min/@Max at service layer)
    private String title;
    private String comment;

    @Builder.Default
    private List<String> images = new ArrayList<>();   // Cloudinary review photo URLs

    // ── Trust signals ────────────────────────────────────
    private boolean isVerifiedPurchase;  // Checked against order history
    private boolean isApproved;          // Must be approved before showing publicly

    // ── Admin response ───────────────────────────────────
    private String  adminReply;
    private Instant adminReplyAt;

    // ── Engagement ───────────────────────────────────────
    private int helpfulCount;   // "Found this helpful" upvote count
    
    @Builder.Default
    private List<String> helpfulMarkedBy = new ArrayList<>();
    
    private int reportCount;    // Flagged as inappropriate

    // ── Timestamps ───────────────────────────────────────
    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;
}
