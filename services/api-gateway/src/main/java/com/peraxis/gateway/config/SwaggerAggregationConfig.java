package com.peraxis.gateway.config;

import org.springdoc.core.properties.AbstractSwaggerUiConfigProperties;
import org.springdoc.core.properties.SwaggerUiConfigProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteDefinitionLocator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Primary;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.server.*;

import java.util.*;

/**
 * Proxies OpenAPI docs from each downstream service so that a single Swagger UI
 * at /swagger-ui.html shows all microservice APIs.
 *
 * Downstream services expose /api-docs at their port; the gateway fetches them
 * and
 * re-serves them at /v3/api-docs/{service}.
 */
@Configuration
public class SwaggerAggregationConfig {

    /** Base URLs of each service — injected from env/config */
    @Value("${AUTH_SERVICE_URL:http://localhost:8081}")
    private String authUrl;
    @Value("${PRODUCT_SERVICE_URL:http://product-service:8082}")
    private String productUrl;
    @Value("${ORDER_SERVICE_URL:http://order-service:8083}")
    private String orderUrl;
    @Value("${PAYMENT_SERVICE_URL:http://payment-service:8084}")
    private String paymentUrl;
    @Value("${NOTIFICATION_SERVICE_URL:http://notification-service:8085}")
    private String notificationUrl;
    @Value("${SEARCH_SERVICE_URL:http://search-service:8086}")
    private String searchUrl;
    @Value("${ADMIN_SERVICE_URL:http://admin-service:8087}")
    private String adminUrl;

    private final WebClient webClient = WebClient.builder().build();

    /**
     * Router that proxies /v3/api-docs/{service} → downstream /api-docs.
     *
     * e.g. GET /v3/api-docs/auth → http://auth-service:8081/api-docs
     */
    @Bean
    public RouterFunction<ServerResponse> apiDocsRouter() {
        Map<String, String> serviceUrls = Map.of(
                "auth", authUrl,
                "product", productUrl,
                "order", orderUrl,
                "payment", paymentUrl,
                "notification", notificationUrl,
                "search", searchUrl,
                "admin", adminUrl);

        RouterFunctions.Builder routes = RouterFunctions.route();

        serviceUrls.forEach((name, baseUrl) -> routes.GET("/v3/api-docs/" + name,
                req -> webClient.get()
                        .uri(baseUrl + "/api-docs")
                        .retrieve()
                        .bodyToMono(String.class)
                        .flatMap(body -> ServerResponse.ok()
                                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                                .bodyValue(body))
                        .onErrorResume(e -> ServerResponse.ok()
                                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                                .bodyValue("{\"openapi\":\"3.0.1\",\"info\":{\"title\":\"" + name
                                        + " (unavailable)\",\"version\":\"0\"},\"paths\":{}}"))));

        return routes.build();
    }
}
