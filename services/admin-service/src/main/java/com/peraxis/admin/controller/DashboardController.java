package com.peraxis.admin.controller;

import com.peraxis.admin.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Admin dashboard analytics and overview metrics")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/overview")
    @Operation(summary = "Complete dashboard overview — revenue, orders, users, recent activity")
    public ResponseEntity<Map<String, Object>> overview() {
        return ResponseEntity.ok(dashboardService.getOverview());
    }

    @GetMapping("/revenue-chart")
    @Operation(summary = "Daily revenue data points for chart (7d/30d/90d/1y)")
    public ResponseEntity<List<Map<String, Object>>> revenueChart(
        @RequestParam(defaultValue = "30d") String period) {
        return ResponseEntity.ok(dashboardService.getRevenueChart(period));
    }

    @GetMapping("/orders-chart")
    @Operation(summary = "Daily order count data points for chart")
    public ResponseEntity<List<Map<String, Object>>> ordersChart(
        @RequestParam(defaultValue = "30d") String period) {
        return ResponseEntity.ok(dashboardService.getOrdersChart(period));
    }

    @GetMapping("/top-products")
    @Operation(summary = "Top selling products by revenue")
    public ResponseEntity<List<Map<String, Object>>> topProducts(
        @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(dashboardService.getTopProducts(limit));
    }

    @GetMapping("/user-growth")
    @Operation(summary = "New user registrations over time")
    public ResponseEntity<List<Map<String, Object>>> userGrowth(
        @RequestParam(defaultValue = "30d") String period) {
        return ResponseEntity.ok(dashboardService.getUserGrowth(period));
    }

    @GetMapping("/order-status-distribution")
    @Operation(summary = "Order count by status — for pie chart")
    public ResponseEntity<List<Map<String, Object>>> orderStatusDistribution() {
        return ResponseEntity.ok(dashboardService.getOrderStatusDistribution());
    }

    @GetMapping("/payment-method-breakdown")
    @Operation(summary = "Payment breakdown by method (UPI, Card, NetBanking...)")
    public ResponseEntity<List<Map<String, Object>>> paymentMethodBreakdown() {
        return ResponseEntity.ok(dashboardService.getPaymentMethodBreakdown());
    }

    @GetMapping("/hourly-traffic")
    @Operation(summary = "Orders and revenue by hour of day over last 30 days — for heatmap")
    public ResponseEntity<List<Map<String, Object>>> hourlyTraffic() {
        return ResponseEntity.ok(dashboardService.getHourlyTraffic());
    }
}
