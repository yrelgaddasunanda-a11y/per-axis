package com.peraxis.search.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

/**
 * Configures a WebClient for the Meilisearch HTTP API.
 * All requests are pre-authorized with the master key.
 */
@Slf4j
@Configuration
public class MeilisearchConfig {

    @Value("${meilisearch.url}")        private String meilisearchUrl;
    @Value("${meilisearch.master-key}") private String masterKey;

    @Bean(name = "meilisearchWebClient")
    public WebClient meilisearchWebClient() {
        return WebClient.builder()
            .baseUrl(meilisearchUrl)
            .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + masterKey)
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .filter(logRequest())
            .filter(logResponse())
            .codecs(c -> c.defaultCodecs().maxInMemorySize(16 * 1024 * 1024)) // 16MB for reindex
            .build();
    }

    /** Also expose a plain product-service WebClient for reindex. */
    @Bean(name = "productServiceWebClient")
    public WebClient productServiceWebClient(
        @Value("${product-service.url}") String productServiceUrl) {
        return WebClient.builder()
            .baseUrl(productServiceUrl)
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .build();
    }

    private ExchangeFilterFunction logRequest() {
        return ExchangeFilterFunction.ofRequestProcessor(req -> {
            log.debug("Meilisearch → {} {}", req.method(), req.url());
            return Mono.just(req);
        });
    }

    private ExchangeFilterFunction logResponse() {
        return ExchangeFilterFunction.ofResponseProcessor(res -> {
            log.debug("Meilisearch ← {}", res.statusCode());
            return Mono.just(res);
        });
    }
}
