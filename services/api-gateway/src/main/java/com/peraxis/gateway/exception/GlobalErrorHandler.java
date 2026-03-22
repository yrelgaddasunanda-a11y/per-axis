package com.peraxis.gateway.exception;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.cloud.gateway.support.NotFoundException;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Global reactive error handler for the API Gateway.
 * Converts all unhandled exceptions into clean JSON responses with the correct status.
 *
 * Handles:
 *  - 401 Unauthorized     (ResponseStatusException 401)
 *  - 403 Forbidden        (ResponseStatusException 403)
 *  - 429 Too Many Requests (rate limiter)
 *  - 503 Service Unavailable (circuit breaker open / downstream gone)
 *  - 504 Gateway Timeout  (timelimiter exceeded)
 *  - 500 Internal Error   (catch-all)
 */
@Slf4j
@Order(-1)   // Run before Spring Boot's DefaultErrorWebExceptionHandler
@Component
@RequiredArgsConstructor
public class GlobalErrorHandler implements ErrorWebExceptionHandler {

    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        ServerHttpResponse response = exchange.getResponse();

        HttpStatus status;
        String     error;
        String     message;

        // ── Classify exception ────────────────────────────
        if (ex instanceof ResponseStatusException rse) {
            status  = HttpStatus.resolve(rse.getStatusCode().value());
            if (status == null) status = HttpStatus.INTERNAL_SERVER_ERROR;
            error   = status.getReasonPhrase().toUpperCase().replace(" ", "_");
            message = rse.getReason() != null ? rse.getReason() : status.getReasonPhrase();
        } else if (ex instanceof NotFoundException) {
            status  = HttpStatus.NOT_FOUND;
            error   = "NOT_FOUND";
            message = "Route or service not found";
        } else if (ex instanceof io.github.resilience4j.circuitbreaker.CallNotPermittedException) {
            status  = HttpStatus.SERVICE_UNAVAILABLE;
            error   = "CIRCUIT_BREAKER_OPEN";
            message = "Service is temporarily unavailable. Please try again shortly.";
            log.warn("Circuit breaker open: {}", ex.getMessage());
        } else if (ex instanceof java.util.concurrent.TimeoutException
                || ex instanceof io.netty.channel.ConnectTimeoutException) {
            status  = HttpStatus.GATEWAY_TIMEOUT;
            error   = "GATEWAY_TIMEOUT";
            message = "Upstream service did not respond in time. Please retry.";
        } else {
            status  = HttpStatus.INTERNAL_SERVER_ERROR;
            error   = "INTERNAL_ERROR";
            message = "An unexpected error occurred";
            log.error("Unhandled gateway error: {}", ex.getMessage(), ex);
        }

        // ── Custom messages for common status codes ────────
        if (status == HttpStatus.TOO_MANY_REQUESTS) {
            error   = "RATE_LIMIT_EXCEEDED";
            message = "Too many requests. Please slow down and try again.";
        }

        // ── Build response ────────────────────────────────
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        String correlationId = exchange.getRequest().getHeaders()
            .getFirst("X-Correlation-ID");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp",     Instant.now().toString());
        body.put("status",        status.value());
        body.put("error",         error);
        body.put("message",       message);
        body.put("path",          exchange.getRequest().getURI().getPath());
        if (correlationId != null) body.put("correlationId", correlationId);

        try {
            byte[] bytes = objectMapper.writeValueAsBytes(body);
            DataBuffer buf = response.bufferFactory().wrap(bytes);
            return response.writeWith(Mono.just(buf));
        } catch (JsonProcessingException e) {
            DataBuffer buf = response.bufferFactory()
                .wrap("{\"error\":\"INTERNAL_ERROR\"}".getBytes(StandardCharsets.UTF_8));
            return response.writeWith(Mono.just(buf));
        }
    }
}
