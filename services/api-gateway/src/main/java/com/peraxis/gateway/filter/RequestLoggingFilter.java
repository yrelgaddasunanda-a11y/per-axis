package com.peraxis.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Logs every request: method, path, status code, and total duration.
 * Also adds X-Response-Time header to the response.
 * Runs at order -150 — after CorrelationId is set, before auth.
 */
@Slf4j
@Component
public class RequestLoggingFilter implements GlobalFilter, Ordered {

    @Override
    public int getOrder() { return -150; }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long start  = System.currentTimeMillis();
        String path = exchange.getRequest().getURI().getPath();
        String method = exchange.getRequest().getMethod().name();
        String correlationId = exchange.getRequest().getHeaders()
            .getFirst(CorrelationIdFilter.CORRELATION_ID_HEADER);

        log.info("→ {} {} [correlationId={}]", method, path, correlationId);

        return chain.filter(exchange).then(Mono.fromRunnable(() -> {
            long elapsed = System.currentTimeMillis() - start;
            int status = exchange.getResponse().getStatusCode() != null
                ? exchange.getResponse().getStatusCode().value() : 0;

            log.info("← {} {} {} {}ms [correlationId={}]",
                method, path, status, elapsed, correlationId);

            // X-Response-Time must be set before the response is committed
            exchange.getResponse().getHeaders()
                .add("X-Response-Time", elapsed + "ms");
        }));
    }
}
