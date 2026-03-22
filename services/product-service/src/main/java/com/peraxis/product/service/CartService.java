package com.peraxis.product.service;

import com.peraxis.product.document.Cart;
import com.peraxis.product.document.Cart.CartItem;
import com.peraxis.product.document.Product;
import com.peraxis.product.dto.request.AddToCartRequest;
import com.peraxis.product.exception.ProductNotFoundException;
import com.peraxis.product.kafka.ProductEventProducer;
import com.peraxis.product.repository.CartRepository;
import com.peraxis.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository       cartRepository;
    private final ProductRepository    productRepository;
    private final ProductEventProducer eventProducer;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String CART_KEY_PREFIX = "cart:";
    private static final long   CART_REDIS_TTL  = 86400L; // 24hr

    // ── Get Cart ─────────────────────────────────────────

    public Cart getCart(String userId, String sessionId) {
        String key = cartKey(userId, sessionId);

        // 1. Try Redis first
        Object cached = redisTemplate.opsForValue().get(key);
        if (cached instanceof Cart c) return c;

        // 2. Fallback to MongoDB
        Optional<Cart> cart = userId != null
            ? cartRepository.findByUserId(userId)
            : cartRepository.findBySessionId(sessionId);

        Cart found = cart.orElseGet(() -> Cart.builder()
            .userId(userId)
            .sessionId(sessionId)
            .items(new ArrayList<>())
            .subtotal(BigDecimal.ZERO)
            .lastActivityAt(Instant.now())
            .expiresAt(userId != null
                ? Instant.now().plusSeconds(30 * 24 * 3600)
                : Instant.now().plusSeconds(7 * 24 * 3600))
            .build());

        cacheCart(key, found);
        return found;
    }

    // ── Add to Cart ───────────────────────────────────────

    public Cart addToCart(String userId, String sessionId, AddToCartRequest req) {
        Product product = productRepository.findById(req.getProductId())
            .orElseThrow(() -> new ProductNotFoundException("Product not found"));

        int available = product.getStock();
        if (req.getVariantId() != null) {
            available = product.getVariants().stream()
                .filter(v -> req.getVariantId().equals(v.getId()))
                .mapToInt(v -> v.getStock()).findFirst().orElse(0);
        }
        if (available < req.getQuantity()) {
            throw new IllegalStateException("Insufficient stock. Available: " + available);
        }

        Cart cart = getCart(userId, sessionId);
        BigDecimal price = req.getVariantId() != null
            ? product.getVariants().stream()
                .filter(v -> req.getVariantId().equals(v.getId()))
                .map(v -> v.getPrice()).findFirst().orElse(product.getBasePrice())
            : product.getBasePrice();

        // Find existing item or add new one
        Optional<CartItem> existing = cart.getItems().stream()
            .filter(i -> req.getProductId().equals(i.getProductId())
                && Objects.equals(req.getVariantId(), i.getVariantId()))
            .findFirst();

        if (existing.isPresent()) {
            CartItem item = existing.get();
            item.setQuantity(item.getQuantity() + req.getQuantity());
            item.setTotalPrice(price.multiply(BigDecimal.valueOf(item.getQuantity())));
        } else {
            String primaryImageUrl = product.getImages() != null && !product.getImages().isEmpty()
                ? product.getImages().get(0).getUrl() : null;
            cart.getItems().add(CartItem.builder()
                .productId(req.getProductId())
                .productName(product.getName())
                .productImage(primaryImageUrl)
                .variantId(req.getVariantId())
                .quantity(req.getQuantity())
                .unitPrice(price)
                .totalPrice(price.multiply(BigDecimal.valueOf(req.getQuantity())))
                .stock(available)
                .build());
        }

        recalculateSubtotal(cart);
        cart.setLastActivityAt(Instant.now());
        Cart saved = cartRepository.save(cart);
        cacheCart(cartKey(userId, sessionId), saved);
        eventProducer.publishCartUpdated(userId, sessionId, cart.getItems().size());
        return saved;
    }

    // ── Update item quantity ──────────────────────────────

    public Cart updateCartItem(String userId, String sessionId, String productId, String variantId, int quantity) {
        Cart cart = getCart(userId, sessionId);
        cart.getItems().stream()
            .filter(i -> productId.equals(i.getProductId()) && Objects.equals(variantId, i.getVariantId()))
            .findFirst().ifPresent(item -> {
                if (quantity <= 0) {
                    cart.getItems().remove(item);
                } else {
                    item.setQuantity(quantity);
                    item.setTotalPrice(item.getUnitPrice().multiply(BigDecimal.valueOf(quantity)));
                }
            });
        recalculateSubtotal(cart);
        Cart saved = cartRepository.save(cart);
        cacheCart(cartKey(userId, sessionId), saved);
        return saved;
    }

    // ── Remove item ───────────────────────────────────────

    public Cart removeFromCart(String userId, String sessionId, String productId, String variantId) {
        return updateCartItem(userId, sessionId, productId, variantId, 0);
    }

    // ── Clear ─────────────────────────────────────────────

    public void clearCart(String userId, String sessionId) {
        Cart cart = getCart(userId, sessionId);
        cart.getItems().clear();
        cart.setSubtotal(BigDecimal.ZERO);
        cartRepository.save(cart);
        redisTemplate.delete(cartKey(userId, sessionId));
    }

    // ── Merge (guest → user on login) ────────────────────

    public Cart mergeCarts(String sessionId, String userId) {
        Optional<Cart> guestCart = cartRepository.findBySessionId(sessionId);
        if (guestCart.isEmpty()) return getCart(userId, null);

        Cart userCart = cartRepository.findByUserId(userId)
            .orElseGet(() -> Cart.builder().userId(userId).items(new ArrayList<>())
                .subtotal(BigDecimal.ZERO).lastActivityAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(30 * 24 * 3600)).build());

        // Merge guest items into user cart (user cart wins on conflict)
        for (CartItem guestItem : guestCart.get().getItems()) {
            boolean alreadyInCart = userCart.getItems().stream()
                .anyMatch(i -> guestItem.getProductId().equals(i.getProductId())
                    && Objects.equals(guestItem.getVariantId(), i.getVariantId()));
            if (!alreadyInCart) userCart.getItems().add(guestItem);
        }
        cartRepository.delete(guestCart.get());
        recalculateSubtotal(userCart);
        Cart saved = cartRepository.save(userCart);
        cacheCart(cartKey(userId, null), saved);
        return saved;
    }

    // ── Validate cart stock ───────────────────────────────

    public List<CartItem> validateCart(String userId, String sessionId) {
        Cart cart = getCart(userId, sessionId);
        List<CartItem> invalid = new ArrayList<>();
        for (CartItem item : cart.getItems()) {
            productRepository.findById(item.getProductId()).ifPresentOrElse(p -> {
                int available = item.getVariantId() != null
                    ? p.getVariants().stream().filter(v -> item.getVariantId().equals(v.getId()))
                        .mapToInt(v -> v.getStock()).findFirst().orElse(0)
                    : p.getStock();
                if (available < item.getQuantity()) {
                    item.setStock(available);
                    invalid.add(item);
                }
            }, () -> invalid.add(item));
        }
        return invalid;
    }

    // ── Helpers ───────────────────────────────────────────

    private void recalculateSubtotal(Cart cart) {
        BigDecimal total = cart.getItems().stream()
            .map(CartItem::getTotalPrice)
            .filter(Objects::nonNull)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        cart.setSubtotal(total);
    }

    private void cacheCart(String key, Cart cart) {
        try {
            redisTemplate.opsForValue().set(key, cart, CART_REDIS_TTL, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("Redis cart cache write failed: {}", e.getMessage());
        }
    }

    private String cartKey(String userId, String sessionId) {
        return CART_KEY_PREFIX + (userId != null ? "user:" + userId : "session:" + sessionId);
    }
}
