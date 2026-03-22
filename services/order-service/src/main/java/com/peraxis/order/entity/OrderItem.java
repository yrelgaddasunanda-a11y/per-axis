package com.peraxis.order.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "order_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "product_id", nullable = false, length = 100)
    private String productId;

    @Column(name = "product_name", nullable = false)
    private String productName;

    @Column(name = "product_image")
    private String productImage;

    @Column(name = "product_slug", length = 300)
    private String productSlug;

    @Column(name = "variant_id", length = 100)
    private String variantId;              // null for single-variant products

    @Column(name = "variant_name", length = 200)
    private String variantName;            // e.g. "Red - XL"

    @Column(name = "sku", length = 100)
    private String sku;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;         // price at time of order

    @Column(name = "total_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalPrice;        // unitPrice × quantity

    @Column(name = "discount_per_item", precision = 10, scale = 2)
    private BigDecimal discountPerItem = BigDecimal.ZERO;
}
