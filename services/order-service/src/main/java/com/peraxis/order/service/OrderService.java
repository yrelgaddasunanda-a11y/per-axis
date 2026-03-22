package com.peraxis.order.service;

import com.peraxis.order.dto.CreateOrderRequest;
import com.peraxis.order.dto.StockCheckResult;
import com.peraxis.order.entity.Coupon;
import com.peraxis.order.entity.Order;
import com.peraxis.order.entity.Order.*;
import com.peraxis.order.entity.OrderItem;
import com.peraxis.order.exception.OrderNotFoundException;
import com.peraxis.order.grpc.ProductServiceGrpcClient;
import com.peraxis.order.kafka.OrderEventProducer;
import com.peraxis.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository          orderRepository;
    private final CouponService            couponService;
    private final ProductServiceGrpcClient productClient;
    private final OrderEventProducer       eventProducer;

    @Value("${order.tax-rate:0.18}")               private double taxRate;
    @Value("${order.free-shipping-threshold:499}")  private int freeShippingThreshold;
    @Value("${order.shipping-fee:49}")              private int shippingFee;

    // Sequence for order numbers — in production use a DB sequence
    private static final AtomicLong ORDER_SEQ = new AtomicLong(1000);

    // ── Create Order ───────────────────────────────────────

    @Transactional
    public Order createOrder(UUID userId, CreateOrderRequest req) {
        // 1. Check stock for all items via gRPC
        for (CreateOrderRequest.OrderItemRequest item : req.getItems()) {
            StockCheckResult check = productClient.checkStock(
                item.getProductId(), item.getVariantId(), item.getQuantity());
            if (!check.isAvailable()) {
                throw new IllegalStateException(
                    "Insufficient stock for '" + item.getProductName() + "': " + check.getMessage());
            }
        }

        // 2. Calculate subtotal
        BigDecimal subtotal = req.getItems().stream()
            .map(i -> i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 3. Apply coupon
        BigDecimal discountAmount = BigDecimal.ZERO;
        String appliedCouponCode = null;
        if (req.getCouponCode() != null && !req.getCouponCode().isBlank()) {
            Coupon coupon = couponService.validateCoupon(req.getCouponCode(), userId, subtotal);
            discountAmount = coupon.calculateDiscount(subtotal);
            appliedCouponCode = coupon.getCode();
        }

        BigDecimal afterDiscount = subtotal.subtract(discountAmount).max(BigDecimal.ZERO);

        // 4. GST + Shipping
        BigDecimal taxAmount     = afterDiscount.multiply(BigDecimal.valueOf(taxRate))
                                                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal shippingFeeAmt = subtotal.compareTo(BigDecimal.valueOf(freeShippingThreshold)) >= 0
                                    ? BigDecimal.ZERO
                                    : BigDecimal.valueOf(shippingFee);
        BigDecimal totalAmount   = afterDiscount.add(taxAmount).add(shippingFeeAmt)
                                                .setScale(2, RoundingMode.HALF_UP);

        // 5. Reserve stock via gRPC
        String orderId = UUID.randomUUID().toString();  // temp ID for reservation
        List<Map<String, Object>> grpcItems = req.getItems().stream().map(i -> Map.of(
            "productId", (Object) i.getProductId(),
            "variantId", i.getVariantId() != null ? i.getVariantId() : "",
            "quantity",  i.getQuantity()
        )).collect(Collectors.toList());

        boolean reserved = productClient.reserveStock(orderId, grpcItems);
        if (!reserved) {
            throw new IllegalStateException("Failed to reserve stock. Please try again.");
        }

        // 6. Build shipping address snapshot
        CreateOrderRequest.ShippingAddress addr = req.getShippingAddress();

        // 7. Build and persist Order
        String orderNumber = "PA-" + java.time.Year.now().getValue()
            + "-" + String.format("%05d", ORDER_SEQ.getAndIncrement());

        Order order = Order.builder()
            .orderNumber(orderNumber)
            .userId(userId)
            .status(OrderStatus.PENDING)
            .shippingName(addr.getFullName())
            .shippingPhone(addr.getPhone())
            .shippingAddress(addr.getAddressLine1()
                + (addr.getAddressLine2() != null ? ", " + addr.getAddressLine2() : ""))
            .shippingCity(addr.getCity())
            .shippingState(addr.getState())
            .shippingPincode(addr.getPincode())
            .shippingCountry(addr.getCountry())
            .subtotal(subtotal)
            .couponCode(appliedCouponCode)
            .discountAmount(discountAmount)
            .taxAmount(taxAmount)
            .shippingFee(shippingFeeAmt)
            .totalAmount(totalAmount)
            .paymentMethod(req.getPaymentMethod())
            .paymentStatus(PaymentStatus.PENDING)
            .customerNotes(req.getCustomerNotes())
            .items(new ArrayList<>())
            .build();

        order = orderRepository.save(order);

        // 8. Build and attach order items
        for (CreateOrderRequest.OrderItemRequest itemReq : req.getItems()) {
            order.getItems().add(OrderItem.builder()
                .order(order)
                .productId(itemReq.getProductId())
                .productName(itemReq.getProductName())
                .productImage(itemReq.getProductImage())
                .productSlug(itemReq.getProductSlug())
                .variantId(itemReq.getVariantId())
                .variantName(itemReq.getVariantName())
                .sku(itemReq.getSku())
                .quantity(itemReq.getQuantity())
                .unitPrice(itemReq.getUnitPrice())
                .totalPrice(itemReq.getUnitPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity())))
                .build());
        }

        order = orderRepository.save(order);

        // 9. Increment coupon usage
        if (appliedCouponCode != null) {
            couponService.incrementCouponUsage(appliedCouponCode);
        }

        eventProducer.publishOrderCreated(order);
        return order;
    }

    // ── Confirm Order (payment success) ────────────────────

    @Transactional
    public Order confirmOrder(UUID orderId, String paymentId) {
        Order order = findById(orderId);
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new IllegalStateException("Order is not in PENDING state");
        }

        order.setStatus(OrderStatus.CONFIRMED);
        order.setPaymentId(paymentId);
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setPaidAt(Instant.now());
        order.setConfirmedAt(Instant.now());

        order = orderRepository.save(order);

        // Confirm stock deduction via gRPC (from reservation to permanent deduction)
        List<Map<String, Object>> grpcItems = order.getItems().stream().map(i -> Map.of(
            "productId", (Object) i.getProductId(),
            "variantId", i.getVariantId() != null ? i.getVariantId() : "",
            "quantity",  i.getQuantity()
        )).collect(Collectors.toList());
        productClient.confirmStockDeduction(orderId.toString());

        eventProducer.publishOrderConfirmed(order);
        return order;
    }

    // ── Cancel Order ───────────────────────────────────────

    @Transactional
    public Order cancelOrder(UUID orderId, String reason, UUID requestingUserId, boolean isAdmin) {
        Order order = findById(orderId);

        if (!isAdmin && !order.getUserId().equals(requestingUserId)) {
            throw new AccessDeniedException("Cannot cancel another user's order");
        }

        Set<OrderStatus> cancellable = Set.of(OrderStatus.PENDING, OrderStatus.CONFIRMED);
        if (!cancellable.contains(order.getStatus())) {
            throw new IllegalStateException("Order cannot be cancelled in status: " + order.getStatus());
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setCancellationReason(reason);
        order.setCancelledAt(Instant.now());

        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            order.setPaymentStatus(PaymentStatus.REFUNDED);
            // Refund trigger: publish event — payment-service listens
        }

        order = orderRepository.save(order);

        // Release reserved stock
        List<Map<String, Object>> grpcItems = order.getItems().stream().map(i -> Map.of(
            "productId", (Object) i.getProductId(),
            "variantId", i.getVariantId() != null ? i.getVariantId() : "",
            "quantity",  i.getQuantity()
        )).collect(Collectors.toList());
        productClient.releaseStock(orderId.toString(), grpcItems);

        eventProducer.publishOrderCancelled(order, reason);
        return order;
    }

    // ── Update Status (Admin) ─────────────────────────────

    private static final Map<OrderStatus, Set<OrderStatus>> VALID_TRANSITIONS = Map.of(
        OrderStatus.CONFIRMED,   Set.of(OrderStatus.PROCESSING),
        OrderStatus.PROCESSING,  Set.of(OrderStatus.SHIPPED, OrderStatus.CANCELLED),
        OrderStatus.SHIPPED,     Set.of(OrderStatus.OUT_FOR_DELIVERY),
        OrderStatus.OUT_FOR_DELIVERY, Set.of(OrderStatus.DELIVERED)
    );

    @Transactional
    public Order updateOrderStatus(UUID orderId, OrderStatus newStatus) {
        Order order = findById(orderId);
        OrderStatus current = order.getStatus();

        if (!VALID_TRANSITIONS.getOrDefault(current, Set.of()).contains(newStatus)) {
            throw new IllegalStateException(
                "Invalid status transition: " + current + " → " + newStatus);
        }

        order.setStatus(newStatus);
        Instant now = Instant.now();
        switch (newStatus) {
            case SHIPPED         -> { order.setShippedAt(now); }
            case DELIVERED       -> { order.setDeliveredAt(now);
                                      eventProducer.publishOrderDelivered(order); }
            case CANCELLED       -> { order.setCancelledAt(now); }
            default              -> {}
        }

        order = orderRepository.save(order);
        eventProducer.publishStatusUpdated(order);
        return order;
    }

    // ── Queries ───────────────────────────────────────────

    @Transactional(readOnly = true)
    public Order getOrderById(UUID orderId, UUID requestingUserId, boolean isAdmin) {
        Order order = findById(orderId);
        if (!isAdmin && !order.getUserId().equals(requestingUserId)) {
            throw new AccessDeniedException("Access denied");
        }
        return order;
    }

    @Transactional(readOnly = true)
    public Page<Order> getOrdersByUser(UUID userId, int page, int size, OrderStatus status) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return status != null
            ? orderRepository.findByUserIdAndStatus(userId, status, pageable)
            : orderRepository.findByUserId(userId, pageable);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getOrderStats(Instant from, Instant to) {
        return Map.of(
            "totalRevenue",        orderRepository.sumRevenue(from, to),
            "totalOrders",         orderRepository.countOrders(from, to),
            "uniqueCustomers",     orderRepository.countUniqueCustomers(from, to),
            "averageOrderValue",   orderRepository.averageOrderValue(from, to),
            "ordersByStatus",      orderRepository.countByStatus(from, to)
        );
    }

    @Transactional(readOnly = true)
    public Map<String, Object> generateInvoice(UUID orderId) {
        Order order = findById(orderId);
        return Map.of(
            "orderNumber",   order.getOrderNumber(),
            "orderId",       order.getId(),
            "userId",        order.getUserId(),
            "items",         order.getItems(),
            "subtotal",      order.getSubtotal(),
            "discount",      order.getDiscountAmount(),
            "tax",           order.getTaxAmount(),
            "shipping",      order.getShippingFee(),
            "total",         order.getTotalAmount(),
            "createdAt",     order.getCreatedAt()
        );
    }

    // ── Helper ────────────────────────────────────────────

    public Order findById(UUID orderId) {
        return orderRepository.findById(orderId)
            .orElseThrow(() -> new OrderNotFoundException("Order not found: " + orderId));
    }

    /** Exposed for AdminOrderController to use JpaRepository directly. */
    public OrderRepository getOrderRepository() {
        return orderRepository;
    }
}
