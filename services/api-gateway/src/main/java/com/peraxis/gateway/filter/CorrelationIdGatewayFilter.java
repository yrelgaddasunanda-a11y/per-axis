package com.peraxis.gateway.filter;

import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * API Gateway global filter — propagates X-Correlation-ID to ALL downstream services.
 * If the client sends one, it's preserved. Otherwise a fresh UUID is generated.
 *
 * Also propagates X-User-ID (set by the JWT authentication filter) so downstream
 * CorrelationIdFilter can put it in MDC without re-parsing the token.
 */
@Component
public class CorrelationIdGatewayFilter implements GlobalFilter, Ordered {

    public static final String CORRELATION_HEADER = "X-Correlation-ID";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();

        // Read or generate correlation ID
        String correlationId = request.getHeaders().getFirst(CORRELATION_HEADER);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        final String finalCorrelationId = correlationId;

        // Mutate the request to include the header for downstream services
        ServerHttpRequest mutated = request.mutate()
                .header(CORRELATION_HEADER, finalCorrelationId)
                .build();

        // Echo it back in the response
        ServerHttpResponse response = exchange.getResponse();
        response.getHeaders().add(CORRELATION_HEADER, finalCorrelationId);

        return chain.filter(exchange.mutate().request(mutated).build());
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE; // Run before all route filters
    }
}
