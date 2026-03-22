package com.peraxis.search.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

/**
 * Persisted record of each user search for analytics purposes.
 */
@Entity
@Table(name = "search_events",
       indexes = {
           @Index(name = "idx_search_query", columnList = "query"),
           @Index(name = "idx_search_created", columnList = "created_at")
       })
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SearchEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 500)
    private String query;

    /** Anonymous session id or userId */
    @Column(name = "user_id", length = 100)
    private String userId;

    @Column(name = "session_id", length = 100)
    private String sessionId;

    @Column(name = "results_count")
    private int resultsCount;

    /** If user clicked a result, which product? */
    @Column(name = "clicked_product_id", length = 100)
    private String clickedProductId;

    @Column(name = "category_filter", length = 100)
    private String categoryFilter;

    @Column(name = "processing_time_ms")
    private long processingTimeMs;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
