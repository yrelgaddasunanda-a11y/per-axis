package com.peraxis.product.controller;

import com.peraxis.product.document.Cart;
import com.peraxis.product.dto.request.AddToCartRequest;
import com.peraxis.product.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
@Tag(name = "Cart", description = "Shopping cart management")
public class CartController {

    private final CartService cartService;

    private String userId(UserDetails p)    { return p != null ? p.getUsername() : null; }
    private String session(String s)        { return s; }

    @GetMapping
    @Operation(summary = "Get current cart", security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Cart> getCart(
        @AuthenticationPrincipal UserDetails principal,
        @RequestHeader(value = "X-Session-Id", required = false) String sessionId
    ) {
        return ResponseEntity.ok(cartService.getCart(userId(principal), session(sessionId)));
    }

    @PostMapping
    @Operation(summary = "Add item to cart")
    public ResponseEntity<Cart> addToCart(
        @Valid @RequestBody AddToCartRequest req,
        @AuthenticationPrincipal UserDetails principal,
        @RequestHeader(value = "X-Session-Id", required = false) String sessionId
    ) {
        return ResponseEntity.ok(cartService.addToCart(userId(principal), session(sessionId), req));
    }

    @PutMapping("/{productId}")
    @Operation(summary = "Update cart item quantity")
    public ResponseEntity<Cart> updateItem(
        @PathVariable String productId,
        @RequestParam int quantity,
        @RequestParam(required = false) String variantId,
        @AuthenticationPrincipal UserDetails principal,
        @RequestHeader(value = "X-Session-Id", required = false) String sessionId
    ) {
        return ResponseEntity.ok(cartService.updateCartItem(userId(principal), session(sessionId),
            productId, variantId, quantity));
    }

    @DeleteMapping("/{productId}")
    @Operation(summary = "Remove item from cart")
    public ResponseEntity<Cart> removeItem(
        @PathVariable String productId,
        @RequestParam(required = false) String variantId,
        @AuthenticationPrincipal UserDetails principal,
        @RequestHeader(value = "X-Session-Id", required = false) String sessionId
    ) {
        return ResponseEntity.ok(cartService.removeFromCart(userId(principal), session(sessionId),
            productId, variantId));
    }

    @DeleteMapping
    @Operation(summary = "Clear entire cart")
    public ResponseEntity<Void> clearCart(
        @AuthenticationPrincipal UserDetails principal,
        @RequestHeader(value = "X-Session-Id", required = false) String sessionId
    ) {
        cartService.clearCart(userId(principal), session(sessionId));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/merge")
    @Operation(summary = "Merge guest session cart into authenticated user cart (call on login)",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<Cart> mergeCarts(
        @RequestHeader("X-Session-Id") String sessionId,
        @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(cartService.mergeCarts(sessionId, userId(principal)));
    }

    @GetMapping("/validate")
    @Operation(summary = "Validate cart — returns items with insufficient stock")
    public ResponseEntity<List<?>> validateCart(
        @AuthenticationPrincipal UserDetails principal,
        @RequestHeader(value = "X-Session-Id", required = false) String sessionId
    ) {
        return ResponseEntity.ok(cartService.validateCart(userId(principal), session(sessionId)));
    }
}
