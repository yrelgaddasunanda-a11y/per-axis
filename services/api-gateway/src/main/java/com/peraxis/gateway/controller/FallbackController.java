package com.peraxis.gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

/**
 * Fallback controller — invoked by circuit breakers when a downstream service is down.
 * Returns clean 503 JSON that the UI can display.
 */
@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @RequestMapping("/auth")
    public ResponseEntity<Map<String, Object>> authFallback() {
        return serviceUnavailable("auth-service", "Authentication service is temporarily unavailable. Please try again shortly.");
    }

    @RequestMapping("/product")
    public ResponseEntity<Map<String, Object>> productFallback() {
        return serviceUnavailable("product-service", "Product service is temporarily unavailable. Please try again shortly.");
    }

    @RequestMapping("/order")
    public ResponseEntity<Map<String, Object>> orderFallback() {
        return serviceUnavailable("order-service", "Order service is temporarily unavailable. Please try again shortly.");
    }

    @RequestMapping("/payment")
    public ResponseEntity<Map<String, Object>> paymentFallback() {
        return serviceUnavailable("payment-service", "Payment service is temporarily unavailable. Please do not retry payment — contact support if needed.");
    }

    @RequestMapping("/notification")
    public ResponseEntity<Map<String, Object>> notificationFallback() {
        return serviceUnavailable("notification-service", "Notification service is temporarily unavailable.");
    }

    @RequestMapping("/search")
    public ResponseEntity<Map<String, Object>> searchFallback() {
        return serviceUnavailable("search-service", "Search is temporarily unavailable. Please try browsing categories instead.");
    }

    @RequestMapping("/admin")
    public ResponseEntity<Map<String, Object>> adminFallback() {
        return serviceUnavailable("admin-service", "Admin service is temporarily unavailable. Please try again shortly.");
    }

    private ResponseEntity<Map<String, Object>> serviceUnavailable(String service, String message) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
            "timestamp",       Instant.now().toString(),
            "status",          503,
            "error",           "SERVICE_UNAVAILABLE",
            "message",         message,
            "service",         service,
            "circuitBreaker",  "OPEN"
        ));
    }
}
