package com.peraxis.product.service;

import com.peraxis.product.document.Wishlist;
import com.peraxis.product.document.Wishlist.WishlistItem;
import com.peraxis.product.exception.ProductNotFoundException;
import com.peraxis.product.repository.ProductRepository;
import com.peraxis.product.repository.WishlistRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final ProductRepository  productRepository;
    private final CartService        cartService;

    public Wishlist getWishlist(String userId) {
        return wishlistRepository.findByUserId(userId)
            .orElseGet(() -> wishlistRepository.save(
                Wishlist.builder().userId(userId).items(new ArrayList<>()).build()));
    }

    public Wishlist addToWishlist(String userId, String productId, String variantId) {
        if (!productRepository.existsById(productId))
            throw new ProductNotFoundException("Product not found: " + productId);

        Wishlist wishlist = getWishlist(userId);
        boolean exists = wishlist.getItems().stream()
            .anyMatch(i -> productId.equals(i.getProductId()));
        if (!exists) {
            wishlist.getItems().add(WishlistItem.builder()
                .productId(productId).variantId(variantId).addedAt(Instant.now()).build());
        }
        return wishlistRepository.save(wishlist);
    }

    public Wishlist removeFromWishlist(String userId, String productId) {
        Wishlist wishlist = getWishlist(userId);
        wishlist.getItems().removeIf(i -> productId.equals(i.getProductId()));
        return wishlistRepository.save(wishlist);
    }

    public void clearWishlist(String userId) {
        Wishlist wishlist = getWishlist(userId);
        wishlist.getItems().clear();
        wishlistRepository.save(wishlist);
    }

    /** Move a wishlist item directly into the cart, then remove from wishlist. */
    public void moveToCart(String userId, String productId) {
        removeFromWishlist(userId, productId);
        var req = new com.peraxis.product.dto.request.AddToCartRequest();
        req.setProductId(productId);
        req.setQuantity(1);
        cartService.addToCart(userId, null, req);
    }
}
