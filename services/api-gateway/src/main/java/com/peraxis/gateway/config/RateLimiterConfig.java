package com.peraxis.gateway.config;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import reactor.core.publisher.Mono;

/**
 * Redis rate limiter key resolvers.
 *  - ipKeyResolver:   for unauthenticated endpoints (auth, public)
 *  - userKeyResolver: for authenticated endpoints (bucketed per user)
 */
@Configuration
public class RateLimiterConfig {

    /**
     * Rate-limits by client IP address.
     * Used for /api/auth/* endpoints (login, register, forgot-password).
     */
    @Bean
    @Primary
    public KeyResolver ipKeyResolver() {
        return exchange -> {
            // Respect X-Forwarded-For from load balancer
            String forwarded = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
            String ip;
            if (forwarded != null && !forwarded.isBlank()) {
                ip = forwarded.split(",")[0].trim();
            } else {
                ip = exchange.getRequest().getRemoteAddress() != null
                    ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
                    : "unknown";
            }
            return Mono.just("ip:" + ip);
        };
    }

    /**
     * Rate-limits by authenticated user ID.
     * Falls back to IP if the user is not authenticated.
     */
    @Bean
    public KeyResolver userKeyResolver() {
        return exchange -> {
            String userId = exchange.getRequest().getHeaders().getFirst("X-User-Id");
            if (userId != null && !userId.isBlank()) {
                return Mono.just("user:" + userId);
            }
            // Fallback to IP-based key for anonymous access
            String ip = exchange.getRequest().getRemoteAddress() != null
                ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
                : "unknown";
            return Mono.just("anon:" + ip);
        };
    }

    /**
     * Reactive Redis template for custom rate limiter checks beyond Spring's built-in support.
     */
    @Bean
    public ReactiveRedisTemplate<String, String> reactiveRedisTemplate(
        ReactiveRedisConnectionFactory factory) {
        return new ReactiveRedisTemplate<>(factory, RedisSerializationContext.string());
    }
}
