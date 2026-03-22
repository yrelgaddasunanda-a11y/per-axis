package com.peraxis.product.controller;

import com.peraxis.product.document.Product;
import com.peraxis.product.document.Review;
import com.peraxis.product.dto.request.AddReviewRequest;
import com.peraxis.product.dto.response.PageResponse;
import com.peraxis.product.service.AnalyticsService;
import com.peraxis.product.service.ProductService;
import com.peraxis.product.service.ReviewService;
import com.peraxis.monitoring.annotation.AuditLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(name = "Products", description = "Product catalog endpoints")
public class ProductController {

    private final ProductService  productService;
    private final ReviewService   reviewService;
    private final AnalyticsService analyticsService;

    // ── Public endpoints ──────────────────────────────────

    @GetMapping
    @Operation(summary = "List products with optional filters and pagination")
    public ResponseEntity<PageResponse<Product>> listProducts(
        @RequestParam(required = false) String categoryId,
        @RequestParam(required = false) String brandId,
        @RequestParam(required = false) BigDecimal minPrice,
        @RequestParam(required = false) BigDecimal maxPrice,
        @RequestParam(required = false) Double minRating,
        @RequestParam(required = false) List<String> tags,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(defaultValue = "createdAt") String sortBy,
        @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return ResponseEntity.ok(productService.listProducts(
            categoryId, brandId, minPrice, maxPrice, minRating, tags, page, size, sortBy, sortDir));
    }

    @GetMapping("/search")
    @Operation(summary = "Full-text search via Meilisearch")
    public ResponseEntity<Map<?, ?>> searchProducts(
        @RequestParam String q,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(required = false) String categoryId,
        @RequestParam(required = false) String brandId
    ) {
        Map<String, Object> filters = new HashMap<>();
        if (categoryId != null) filters.put("categoryId", categoryId);
        if (brandId != null)    filters.put("brandId",    brandId);
        return ResponseEntity.ok(productService.searchProducts(q, filters, page, size));
    }

    @GetMapping("/{slug}")
    @Operation(summary = "Get a product by slug")
    public ResponseEntity<Product> getBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(productService.getProductBySlug(slug));
    }

    @GetMapping("/id/{id}")
    @Operation(summary = "Get a product by ID")
    public ResponseEntity<Product> getById(@PathVariable String id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    @GetMapping("/featured")
    @Operation(summary = "Get featured products (cached)")
    public ResponseEntity<List<Product>> getFeatured() {
        return ResponseEntity.ok(productService.getFeaturedProducts());
    }

    @GetMapping("/new-arrivals")
    @Operation(summary = "Get new arrivals (cached)")
    public ResponseEntity<List<Product>> getNewArrivals() {
        return ResponseEntity.ok(productService.getNewArrivals());
    }

    @GetMapping("/best-sellers")
    @Operation(summary = "Get best sellers (cached)")
    public ResponseEntity<List<Product>> getBestSellers() {
        return ResponseEntity.ok(productService.getBestSellers());
    }

    @GetMapping("/{id}/related")
    @Operation(summary = "Get related products based on category")
    public ResponseEntity<List<Product>> getRelated(@PathVariable String id) {
        return ResponseEntity.ok(productService.getRelatedProducts(id));
    }

    // ── Reviews ───────────────────────────────────────────

    @GetMapping("/{productId}/reviews")
    @Operation(summary = "List approved reviews for a product")
    public ResponseEntity<Page<Review>> getReviews(
        @PathVariable String productId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(defaultValue = "createdAt") String sortBy
    ) {
        return ResponseEntity.ok(reviewService.getApprovedReviews(productId, page, size, sortBy));
    }

    @PostMapping("/{productId}/reviews")
    @Operation(summary = "Add a review (authenticated)")
    @AuditLog(action = "REVIEW_ADDED", entityType = "REVIEW", entityIdExpr = "#productId")
    public ResponseEntity<Review> addReview(
        @PathVariable String productId,
        @Valid @RequestBody AddReviewRequest req,
        @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(reviewService.addReview(productId, principal.getUsername(), req));
    }

    @PostMapping("/{productId}/reviews/{reviewId}/helpful")
    @Operation(summary = "Mark a review as helpful (authenticated)")
    public ResponseEntity<Review> markHelpful(
        @PathVariable String productId,
        @PathVariable String reviewId,
        @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(reviewService.markHelpful(reviewId, principal.getUsername()));
    }

    // ── Track view (async, no response body needed) ────────

    @PostMapping("/{id}/track-view")
    @Operation(summary = "Track a product view event")
    public ResponseEntity<Void> trackView(
        @PathVariable String id,
        @RequestHeader(value = "X-Session-Id", required = false) String sessionId,
        @AuthenticationPrincipal UserDetails principal
    ) {
        String userId = principal != null ? principal.getUsername() : null;
        productService.trackProductView(id, userId, sessionId);
        return ResponseEntity.noContent().build();
    }
}
