package com.peraxis.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Adds a unique X-Correlation-ID to every request.
 * If the client already sends one, it is preserved (for distributed tracing).
 * Runs at order -200 — before auth filter so correlation ID is set first.
 */
@Slf4j
@Component
public class CorrelationIdFilter implements GlobalFilter, Ordered {

    public static final String CORRELATION_ID_HEADER = "X-Correlation-ID";

    @Override
    public int getOrder() { return -200; }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String correlationId = exchange.getRequest().getHeaders().getFirst(CORRELATION_ID_HEADER);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = UUID.randomUUID().toString();
        }

        final String finalId = correlationId;

        ServerHttpRequest mutated = exchange.getRequest().mutate()
            .header(CORRELATION_ID_HEADER, finalId)
            .build();

        return chain.filter(exchange.mutate().request(mutated).build())
            .then(Mono.fromRunnable(() ->
                exchange.getResponse().getHeaders().add(CORRELATION_ID_HEADER, finalId)
            ));
    }
}
