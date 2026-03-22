package com.peraxis.product.config;

import com.mongodb.client.MongoClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.config.EnableMongoAuditing;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.IndexOperations;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

import jakarta.annotation.PostConstruct;
import java.time.Duration;

import com.peraxis.product.document.*;

/**
 * MongoDB configuration for the Peraxis product-service.
 *
 * Responsibilities:
 *  1. Enable Spring Data Mongo auditing (@CreatedDate, @LastModifiedDate, @CreatedBy)
 *  2. Ensure programmatic indexes (e.g. TTL) that can't be expressed via annotations
 *  3. Enable Mongo repositories scanning
 */
@Configuration
@EnableMongoAuditing
@EnableMongoRepositories(basePackages = "com.peraxis.product.repository")
public class MongoConfig {

    private final MongoTemplate mongoTemplate;

    public MongoConfig(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    /**
     * Programmatic index creation for indexes that require special options
     * (TTL, partial filters, etc.) not expressible via @Indexed annotation.
     *
     * NOTE: Spring Data Mongo auto-creates @Indexed / @CompoundIndex declarations
     * on application startup — these are additive (missing) indexes only.
     */
    @PostConstruct
    public void ensureIndexes() {
        ensureUserActivityTtlIndex();
        ensureCartTtlIndex();
    }

    /**
     * TTL index on user_activity.createdAt.
     * Raw events are pruned after 90 days — the aggregation jobs should have
     * already processed them into ML features by then.
     */
    private void ensureUserActivityTtlIndex() {
        IndexOperations ops = mongoTemplate.indexOps(UserActivity.class);
        try {
            ops.dropIndex("createdAt"); // Drop conflicting auto-generated index if it exists
        } catch (Exception ignored) {}
        
        ops.ensureIndex(
            new Index()
                .on("createdAt", org.springframework.data.domain.Sort.Direction.ASC)
                .named("ttl_user_activity_90d")
                .expire(Duration.ofDays(90))
        );
    }

    /**
     * TTL index on carts.expiresAt.
     * MongoDB will automatically delete carts where expiresAt has passed.
     * The service layer sets expiresAt to:
     *   - NOW + 30 days for authenticated users
     *   - NOW + 7  days for guest sessions
     */
    private void ensureCartTtlIndex() {
        IndexOperations ops = mongoTemplate.indexOps(Cart.class);
        ops.ensureIndex(
            new Index()
                .on("expiresAt", org.springframework.data.domain.Sort.Direction.ASC)
                .named("ttl_cart_expiry")
                .expire(Duration.ZERO)   // expire AT the expiresAt timestamp (not after)
        );
    }
}
