package com.peraxis.product.controller;

import com.peraxis.product.document.Product;
import com.peraxis.product.dto.request.CreateProductRequest;
import com.peraxis.product.service.ProductService;
import com.peraxis.product.service.ReviewService;
import com.peraxis.product.service.AnalyticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/products")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin - Products", description = "Admin product management")
@SecurityRequirement(name = "bearerAuth")
public class AdminProductController {

    private final ProductService    productService;
    private final ReviewService     reviewService;
    private final AnalyticsService  analyticsService;

    @PostMapping(consumes = "multipart/form-data")
    @Operation(summary = "Create a new product with images")
    public ResponseEntity<Product> createProduct(
        @Valid @RequestPart("data") CreateProductRequest req,
        @RequestPart(value = "images", required = false) List<MultipartFile> images
    ) {
        return ResponseEntity.status(201).body(productService.createProduct(req, images));
    }

    @PutMapping(value = "/{id}", consumes = "multipart/form-data")
    @Operation(summary = "Update product")
    public ResponseEntity<Product> updateProduct(
        @PathVariable String id,
        @Valid @RequestPart("data") CreateProductRequest req,
        @RequestPart(value = "images", required = false) List<MultipartFile> images
    ) {
        return ResponseEntity.ok(productService.updateProduct(id, req, images));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Soft delete product (sets status to ARCHIVED)")
    public ResponseEntity<Void> deleteProduct(@PathVariable String id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get any product by ID (including archived)")
    public ResponseEntity<Product> getProduct(@PathVariable String id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    // ── Review moderation ──────────────────────────────────

    @PostMapping("/{productId}/reviews/{reviewId}/approve")
    @Operation(summary = "Approve a pending review")
    public ResponseEntity<?> approveReview(
        @PathVariable String productId,
        @PathVariable String reviewId
    ) {
        return ResponseEntity.ok(reviewService.approveReview(reviewId));
    }

    @DeleteMapping("/{productId}/reviews/{reviewId}")
    @Operation(summary = "Delete any review (admin override)")
    public ResponseEntity<Void> deleteReview(
        @PathVariable String productId,
        @PathVariable String reviewId
    ) {
        reviewService.deleteReview(reviewId, null, true);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{productId}/reviews/{reviewId}/reply")
    @Operation(summary = "Add admin reply to a review")
    public ResponseEntity<?> addAdminReply(
        @PathVariable String productId,
        @PathVariable String reviewId,
        @RequestBody String reply
    ) {
        return ResponseEntity.ok(reviewService.addAdminReply(reviewId, reply));
    }

    // ── Analytics ─────────────────────────────────────────

    @GetMapping("/{productId}/analytics")
    @Operation(summary = "Get product analytics for a date range")
    public ResponseEntity<?> getAnalytics(
        @PathVariable String productId,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return ResponseEntity.ok(analyticsService.getProductAnalytics(productId, from, to));
    }

    // ── Stock management ──────────────────────────────────

    @PatchMapping("/{productId}/stock")
    @Operation(summary = "Manually adjust product stock")
    public ResponseEntity<Void> adjustStock(
        @PathVariable String productId,
        @RequestParam int delta,
        @RequestParam(required = false) String variantId
    ) {
        productService.updateProductStock(productId, variantId, delta);
        return ResponseEntity.noContent().build();
    }
}
