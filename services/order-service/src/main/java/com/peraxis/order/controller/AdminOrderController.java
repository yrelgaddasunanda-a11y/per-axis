package com.peraxis.order.controller;

import com.peraxis.order.entity.Coupon;
import com.peraxis.order.entity.Order;
import com.peraxis.order.service.CouponService;
import com.peraxis.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin - Orders", description = "Admin order and coupon management")
@SecurityRequirement(name = "bearerAuth")
public class AdminOrderController {

    private final OrderService  orderService;
    private final CouponService couponService;

    @GetMapping
    @Operation(summary = "List all orders with pagination and status filter")
    public ResponseEntity<Page<Order>> listOrders(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(required = false) Order.OrderStatus status
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Order> result = (status != null)
            ? orderService.getOrderRepository().findByStatus(status, pageable)
            : orderService.getOrderRepository().findAll(pageable);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get any order by ID")
    public ResponseEntity<Order> getOrder(@PathVariable UUID id) {
        return ResponseEntity.ok(orderService.findById(id));
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "Update order status (CONFIRMED→PROCESSING→SHIPPED→DELIVERED)")
    public ResponseEntity<Order> updateStatus(
        @PathVariable UUID id,
        @RequestParam Order.OrderStatus status,
        @RequestParam(required = false) String trackingNumber,
        @RequestParam(required = false) String carrier,
        @AuthenticationPrincipal UserDetails principal
    ) {
        Order order = orderService.findById(id);
        if (trackingNumber != null) order.setTrackingNumber(trackingNumber);
        if (carrier        != null) order.setCarrier(carrier);
        return ResponseEntity.ok(orderService.updateOrderStatus(id, status));
    }

    @PutMapping("/{id}/cancel")
    @Operation(summary = "Admin cancel any order")
    public ResponseEntity<Order> adminCancel(
        @PathVariable UUID id,
        @RequestParam(required = false) String reason
    ) {
        return ResponseEntity.ok(orderService.cancelOrder(id,
            reason != null ? reason : "Cancelled by admin", null, true));
    }

    @GetMapping("/stats")
    @Operation(summary = "Get order stats for a date range")
    public ResponseEntity<Map<String, Object>> getStats(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        Instant fromInst = from != null ? from.atStartOfDay(java.time.ZoneOffset.UTC).toInstant()
                                       : Instant.now().minusSeconds(86400 * 30);
        Instant toInst   = to   != null ? to.atStartOfDay(java.time.ZoneOffset.UTC).toInstant()
                                       : Instant.now();
        return ResponseEntity.ok(orderService.getOrderStats(fromInst, toInst));
    }

    @GetMapping("/{id}/invoice")
    @Operation(summary = "Get invoice data for an order")
    public ResponseEntity<Map<String, Object>> getInvoice(@PathVariable UUID id) {
        return ResponseEntity.ok(orderService.generateInvoice(id));
    }

    // ── Coupon admin ──────────────────────────────────────

    @PostMapping("/coupons")
    @Operation(summary = "Create a coupon")
    public ResponseEntity<Coupon> createCoupon(@RequestBody Coupon coupon) {
        return ResponseEntity.status(201).body(couponService.createCoupon(coupon));
    }

    @PutMapping("/coupons/{id}")
    @Operation(summary = "Update a coupon")
    public ResponseEntity<Coupon> updateCoupon(@PathVariable UUID id, @RequestBody Coupon coupon) {
        return ResponseEntity.ok(couponService.updateCoupon(id, coupon));
    }

    @DeleteMapping("/coupons/{id}")
    @Operation(summary = "Disable a coupon")
    public ResponseEntity<Void> deleteCoupon(@PathVariable UUID id) {
        couponService.deleteCoupon(id);
        return ResponseEntity.noContent().build();
    }
}
