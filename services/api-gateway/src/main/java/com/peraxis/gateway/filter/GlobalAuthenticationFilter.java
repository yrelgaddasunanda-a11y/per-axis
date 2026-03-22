package com.peraxis.gateway.filter;

import com.peraxis.gateway.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

/**
 * Intercepts every request, validates JWT on protected routes,
 * and forwards user identity headers downstream (X-User-Id, X-User-Email, X-User-Role).
 *
 * Runs at ORDER -100 (before rate limiter) so auth context is always set first.
 */
@Slf4j
@Component
@ConfigurationProperties(prefix = "gateway")
@RequiredArgsConstructor
public class GlobalAuthenticationFilter implements GlobalFilter, Ordered {

    private final JwtTokenProvider jwtProvider;

    @Setter
    private List<String> publicPaths;

    @Setter
    private List<String> adminPaths;

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    @Override
    public int getOrder() { return -100; }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();

        // ── 1. Public path — pass straight through ────────
        if (isPublicPath(path)) {
            return chain.filter(exchange);
        }

        // ── 2. Extract token ──────────────────────────────
        String token = extractToken(exchange.getRequest());
        if (token == null || token.isBlank()) {
            return unauthorized(exchange, "Missing or malformed Authorization header");
        }

        // ── 3. Validate token ─────────────────────────────
        if (!jwtProvider.validateToken(token)) {
            String msg = jwtProvider.isExpired(token) ? "Token has expired" : "Invalid token";
            return unauthorized(exchange, msg);
        }

        // ── 4. Extract claims ─────────────────────────────
        String userId = jwtProvider.extractUserId(token);
        String email  = jwtProvider.extractEmail(token);
        String role   = jwtProvider.extractRole(token);

        // ── 5. ADMIN route guard ──────────────────────────
        if (isAdminPath(path) && !"ADMIN".equals(role)) {
            return forbidden(exchange, "Insufficient permissions — ADMIN role required");
        }

        // ── 6. Inject identity headers downstream ─────────
        ServerHttpRequest mutated = exchange.getRequest().mutate()
            .header("X-User-Id",    userId != null ? userId : "")
            .header("X-User-Email", email  != null ? email  : "")
            .header("X-User-Role",  role   != null ? role   : "")
            // Remove the raw Authorization header from internal hops (security hygiene)
            // Comment out if downstream services also validate JWT independently
            // .headers(h -> h.remove(HttpHeaders.AUTHORIZATION))
            .build();

        log.debug("Auth OK — userId={} role={} path={}", userId, role, path);
        return chain.filter(exchange.mutate().request(mutated).build());
    }

    // ─────────────────────────────────────────────────────

    private boolean isPublicPath(String path) {
        return publicPaths.stream().anyMatch(p -> PATH_MATCHER.match(p, path));
    }

    private boolean isAdminPath(String path) {
        return adminPaths.stream().anyMatch(p -> PATH_MATCHER.match(p, path));
    }

    private String extractToken(ServerHttpRequest req) {
        String auth = req.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (auth != null && auth.startsWith("Bearer ")) return auth.substring(7);
        return null;
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        return errorResponse(exchange, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", message);
    }

    private Mono<Void> forbidden(ServerWebExchange exchange, String message) {
        return errorResponse(exchange, HttpStatus.FORBIDDEN, "FORBIDDEN", message);
    }

    private Mono<Void> errorResponse(ServerWebExchange exchange, HttpStatus status,
                                     String error, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        String correlationId = exchange.getRequest().getHeaders()
            .getFirst("X-Correlation-ID");

        String body = """
            {"timestamp":"%s","status":%d,"error":"%s","message":"%s","correlationId":"%s"}
            """.formatted(Instant.now(), status.value(), error, message,
                          correlationId != null ? correlationId : "").strip();

        DataBuffer buf = response.bufferFactory()
            .wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buf));
    }
}
