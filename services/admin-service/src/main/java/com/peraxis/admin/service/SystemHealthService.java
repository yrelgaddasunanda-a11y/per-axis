package com.peraxis.admin.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.*;

/**
 * Pings all downstream microservices /actuator/health to build a unified health dashboard.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SystemHealthService {

    private final WebClient.Builder webClientBuilder;

    @Value("${services.auth}")         private String authUrl;
    @Value("${services.product}")      private String productUrl;
    @Value("${services.order}")        private String orderUrl;
    @Value("${services.payment}")      private String paymentUrl;
    @Value("${services.notification}") private String notificationUrl;
    @Value("${services.search}")       private String searchUrl;

    public Map<String, Object> getAllServiceHealth() {
        Map<String, String> urls = Map.of(
            "auth-service",         authUrl,
            "product-service",      productUrl,
            "order-service",        orderUrl,
            "payment-service",      paymentUrl,
            "notification-service", notificationUrl,
            "search-service",       searchUrl
        );

        Map<String, Object> results = new LinkedHashMap<>();

        urls.forEach((name, baseUrl) -> {
            long start = System.currentTimeMillis();
            try {
                String status = webClientBuilder.build()
                    .get()
                    .uri(baseUrl + "/actuator/health")
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(Duration.ofSeconds(5))
                    .map(body -> body.contains("\"status\":\"UP\"") ? "UP" : "DEGRADED")
                    .onErrorReturn("DOWN")
                    .block();
                results.put(name, Map.of(
                    "status", status,
                    "responseTimeMs", System.currentTimeMillis() - start,
                    "url", baseUrl
                ));
            } catch (Exception e) {
                results.put(name, Map.of(
                    "status", "DOWN",
                    "error", e.getMessage(),
                    "responseTimeMs", System.currentTimeMillis() - start
                ));
            }
        });

        long upCount = results.values().stream()
            .filter(v -> ((Map<?,?>)v).get("status").equals("UP"))
            .count();

        results.put("summary", Map.of(
            "total", urls.size(),
            "up",    upCount,
            "down",  urls.size() - upCount,
            "overall", upCount == urls.size() ? "HEALTHY" :
                       upCount == 0 ? "DOWN" : "DEGRADED"
        ));

        return results;
    }
}
