package com.peraxis.admin.controller;

import com.peraxis.admin.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/analytics")
@RequiredArgsConstructor
@Tag(name = "Analytics", description = "Detailed sales, product, user, search and email analytics")
public class AnalyticsController {

    private final DashboardService dashboardService;
    private final WebClient.Builder webClientBuilder;

    @Value("${services.search:http://search-service:8086}") private String searchUrl;

    @GetMapping("/sales")
    @Operation(summary = "Detailed sales analytics for a period")
    public ResponseEntity<Map<String, Object>> salesAnalytics(
        @RequestParam(defaultValue = "30d") String period) {
        return ResponseEntity.ok(Map.of(
            "revenueChart",          dashboardService.getRevenueChart(period),
            "ordersChart",           dashboardService.getOrdersChart(period),
            "paymentMethodBreakdown",dashboardService.getPaymentMethodBreakdown(),
            "orderStatusDistribution",dashboardService.getOrderStatusDistribution(),
            "hourlyTraffic",         dashboardService.getHourlyTraffic()
        ));
    }

    @GetMapping("/products")
    @Operation(summary = "Product performance analytics")
    public ResponseEntity<Map<String, Object>> productAnalytics(
        @RequestParam(defaultValue = "30") int topLimit) {
        return ResponseEntity.ok(Map.of(
            "topProducts", dashboardService.getTopProducts(topLimit)
        ));
    }

    @GetMapping("/users")
    @Operation(summary = "User growth and behavior analytics")
    public ResponseEntity<Map<String, Object>> userAnalytics(
        @RequestParam(defaultValue = "30d") String period) {
        return ResponseEntity.ok(Map.of(
            "userGrowth", dashboardService.getUserGrowth(period)
        ));
    }

    @GetMapping("/email-stats")
    @Operation(summary = "Email delivery rate, sent vs failed from email_logs")
    public ResponseEntity<Map<String, Object>> emailStats() {
        return ResponseEntity.ok(dashboardService.getEmailStats());
    }

    @GetMapping("/search")
    @Operation(summary = "Search analytics from search-service (top queries, zero results, CTR)")
    public ResponseEntity<Map<String, Object>> searchAnalytics(
        @RequestParam(required = false) String from,
        @RequestParam(required = false) String to
    ) {
        // Proxy to search-service analytics endpoint
        String url = searchUrl + "/api/admin/search/analytics"
            + (from != null ? "?from=" + from : "")
            + (to != null   ? (from != null ? "&to=" + to : "?to=" + to) : "");
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> result = webClientBuilder.build()
                .get().uri(url).retrieve()
                .bodyToMono(Map.class)
                .onErrorReturn(Map.of("error", "search-service unavailable"))
                .block();
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.ok(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/ai-performance")
    @Operation(summary = "AI recommendation CTR and chatbot satisfaction scores")
    public ResponseEntity<Map<String, Object>> aiPerformance() {
        // Placeholder — would query recommendation and chatbot tables when AI service is live
        return ResponseEntity.ok(Map.of(
            "recommendationCTR",      "coming_soon",
            "chatbotSatisfactionRate","coming_soon",
            "averageRecommendationScore", "coming_soon"
        ));
    }
}
