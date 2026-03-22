package com.peraxis.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payments")
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "order_id", nullable = false, unique = true)
    private UUID orderId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    // ── Razorpay IDs ──────────────────────────────────────

    @Column(name = "razorpay_order_id", unique = true, length = 100)
    private String razorpayOrderId;       // rzp_order_xxx — created by Razorpay

    @Column(name = "razorpay_payment_id", unique = true, length = 100)
    private String razorpayPaymentId;     // pay_xxx — set after capture

    @Column(name = "razorpay_signature", length = 512)
    private String razorpaySignature;     // HMAC stored for audit

    // ── Refund ────────────────────────────────────────────

    @Column(name = "razorpay_refund_id", length = 100)
    private String razorpayRefundId;

    @Column(name = "refund_amount", precision = 12, scale = 2)
    private BigDecimal refundAmount;

    @Column(name = "refund_reason", length = 500)
    private String refundReason;

    @Column(name = "refunded_at")
    private Instant refundedAt;

    // ── Financials ────────────────────────────────────────

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;             // in INR (full rupees)

    @Column(nullable = false, length = 10)
    private String currency = "INR";

    @Column(name = "payment_method", length = 50)
    private String paymentMethod;          // card / upi / netbanking / wallet

    @Column(name = "payment_gateway", length = 30)
    private String paymentGateway = "RAZORPAY";

    // ── Status ────────────────────────────────────────────

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentStatus status;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    // ── Timestamps ────────────────────────────────────────

    @Column(name = "paid_at")
    private Instant paidAt;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private Instant updatedAt;

    // ── Webhook idempotency ───────────────────────────────

    @Column(name = "last_webhook_event", length = 100)
    private String lastWebhookEvent;       // last Razorpay event type processed

    // ── Enum ──────────────────────────────────────────────

    public enum PaymentStatus {
        CREATED, AUTHORIZED, PAID, FAILED, REFUNDED, PARTIALLY_REFUNDED
    }
}
