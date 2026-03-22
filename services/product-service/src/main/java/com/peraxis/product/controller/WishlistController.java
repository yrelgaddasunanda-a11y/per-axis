package com.peraxis.product.controller;

import com.peraxis.product.document.Wishlist;
import com.peraxis.product.service.WishlistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wishlist")
@RequiredArgsConstructor
@Tag(name = "Wishlist", description = "User wishlist management")
@SecurityRequirement(name = "bearerAuth")
public class WishlistController {

    private final WishlistService wishlistService;

    @GetMapping
    @Operation(summary = "Get user wishlist")
    public ResponseEntity<Wishlist> getWishlist(@AuthenticationPrincipal UserDetails p) {
        return ResponseEntity.ok(wishlistService.getWishlist(p.getUsername()));
    }

    @PostMapping("/{productId}")
    @Operation(summary = "Add product to wishlist")
    public ResponseEntity<Wishlist> addToWishlist(
        @PathVariable String productId,
        @RequestParam(required = false) String variantId,
        @AuthenticationPrincipal UserDetails p
    ) {
        return ResponseEntity.ok(wishlistService.addToWishlist(p.getUsername(), productId, variantId));
    }

    @DeleteMapping("/{productId}")
    @Operation(summary = "Remove product from wishlist")
    public ResponseEntity<Wishlist> removeFromWishlist(
        @PathVariable String productId,
        @AuthenticationPrincipal UserDetails p
    ) {
        return ResponseEntity.ok(wishlistService.removeFromWishlist(p.getUsername(), productId));
    }

    @DeleteMapping
    @Operation(summary = "Clear wishlist")
    public ResponseEntity<Void> clearWishlist(@AuthenticationPrincipal UserDetails p) {
        wishlistService.clearWishlist(p.getUsername());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{productId}/move-to-cart")
    @Operation(summary = "Move wishlist item to cart")
    public ResponseEntity<Void> moveToCart(
        @PathVariable String productId,
        @AuthenticationPrincipal UserDetails p
    ) {
        wishlistService.moveToCart(p.getUsername(), productId);
        return ResponseEntity.noContent().build();
    }
}
