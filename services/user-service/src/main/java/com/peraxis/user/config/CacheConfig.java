package com.peraxis.user.config;

import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;

import java.time.Duration;

/**
 * Redis cache TTL configuration for user-service.
 * Without explicit TTL, @Cacheable entries never expire — causing stale
 * profile data to be served indefinitely after updates.
 *
 * Cache names must match the value= / cacheNames= in @Cacheable annotations.
 */
@Configuration
public class CacheConfig {

    @Bean
    public RedisCacheManagerBuilderCustomizer redisCacheManagerBuilderCustomizer() {
        return builder -> builder
                // User profile data — 5 min TTL
                .withCacheConfiguration("users",
                        RedisCacheConfiguration.defaultCacheConfig()
                                .entryTtl(Duration.ofMinutes(5))
                                .disableCachingNullValues())
                // Address list per user — 10 min TTL
                .withCacheConfiguration("addresses",
                        RedisCacheConfiguration.defaultCacheConfig()
                                .entryTtl(Duration.ofMinutes(10))
                                .disableCachingNullValues())
                // Dashboard stats (order count, spend, etc.) — 15 min TTL
                .withCacheConfiguration("user-stats",
                        RedisCacheConfiguration.defaultCacheConfig()
                                .entryTtl(Duration.ofMinutes(15))
                                .disableCachingNullValues());
    }
}
