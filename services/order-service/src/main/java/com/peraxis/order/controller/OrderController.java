package com.peraxis.order.controller;

import com.peraxis.monitoring.annotation.AuditLog;
import com.peraxis.order.dto.CreateOrderRequest;
import com.peraxis.order.entity.Order;
import com.peraxis.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Customer order management")
@SecurityRequirement(name = "bearerAuth")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @Operation(summary = "Place an order")
    @AuditLog(action = "ORDER_CREATED", entityType = "ORDER")
    public ResponseEntity<Order> createOrder(
        @Valid @RequestBody CreateOrderRequest req,
        @AuthenticationPrincipal UserDetails principal
    ) {
        UUID userId = UUID.fromString(principal.getUsername());
        return ResponseEntity.status(201).body(orderService.createOrder(userId, req));
    }

    @GetMapping
    @Operation(summary = "Get current user's orders (paginated)")
    public ResponseEntity<Page<Order>> getMyOrders(
        @AuthenticationPrincipal UserDetails principal,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(required = false) Order.OrderStatus status
    ) {
        UUID userId = UUID.fromString(principal.getUsername());
        return ResponseEntity.ok(orderService.getOrdersByUser(userId, page, size, status));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get order by ID")
    public ResponseEntity<Order> getOrder(
        @PathVariable UUID id,
        @AuthenticationPrincipal UserDetails principal
    ) {
        UUID userId = UUID.fromString(principal.getUsername());
        return ResponseEntity.ok(orderService.getOrderById(id, userId, false));
    }

    @PutMapping("/{id}/cancel")
    @Operation(summary = "Cancel an order")
    @AuditLog(action = "ORDER_CANCELLED", entityType = "ORDER", entityIdExpr = "#id.toString()")
    public ResponseEntity<Order> cancelOrder(
        @PathVariable UUID id,
        @RequestParam(required = false) String reason,
        @AuthenticationPrincipal UserDetails principal
    ) {
        UUID userId = UUID.fromString(principal.getUsername());
        return ResponseEntity.ok(orderService.cancelOrder(id,
            reason != null ? reason : "Customer requested cancellation", userId, false));
    }
}
