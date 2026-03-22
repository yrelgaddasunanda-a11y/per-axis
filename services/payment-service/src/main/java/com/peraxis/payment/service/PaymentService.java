package com.peraxis.payment.service;

import com.peraxis.payment.dto.VerifyPaymentRequest;
import com.peraxis.payment.entity.Payment;
import com.peraxis.payment.entity.Payment.PaymentStatus;
import com.peraxis.payment.exception.PaymentException;
import com.peraxis.payment.kafka.PaymentEventProducer;
import com.peraxis.payment.repository.PaymentRepository;
import com.razorpay.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository    paymentRepository;
    private final PaymentEventProducer eventProducer;
    private final RazorpayClient       razorpayClient;

    @Value("${razorpay.key-id}")         private String keyId;
    @Value("${razorpay.key-secret}")     private String keySecret;
    @Value("${razorpay.currency:INR}")   private String currency;

    /** Exposed for use in RazorpayWebhookHandler. */
    public PaymentEventProducer getEventProducer() { return eventProducer; }


    // ── Initiate Payment ──────────────────────────────────

    @Transactional
    public Map<String, Object> initiatePayment(UUID orderId, UUID userId, BigDecimal amount) {
        // Check for existing payment
        paymentRepository.findByOrderId(orderId).ifPresent(p -> {
            if (p.getStatus() == PaymentStatus.PAID) {
                throw new PaymentException("Order " + orderId + " is already paid");
            }
        });

        // Create Razorpay order (amount in paise = rupees × 100)
        long amountInPaise = amount.multiply(BigDecimal.valueOf(100)).longValue();
        JSONObject options = new JSONObject();
        options.put("amount",   amountInPaise);
        options.put("currency", currency);
        options.put("receipt",  "order_" + orderId);
        options.put("notes",    new JSONObject(Map.of("orderId", orderId.toString())));

        com.razorpay.Order rzpOrder;
        try {
            rzpOrder = razorpayClient.orders.create(options);
        } catch (RazorpayException e) {
            log.error("Razorpay order creation failed: {}", e.getMessage());
            throw new PaymentException("Failed to create Razorpay order: " + e.getMessage());
        }

        String razorpayOrderId = rzpOrder.get("id");

        // Persist payment record
        Payment payment = Payment.builder()
            .orderId(orderId)
            .userId(userId)
            .razorpayOrderId(razorpayOrderId)
            .amount(amount)
            .currency(currency)
            .status(PaymentStatus.CREATED)
            .build();
        payment = paymentRepository.save(payment);

        eventProducer.publishPaymentInitiated(payment);

        return Map.of(
            "paymentId",       payment.getId(),
            "razorpayOrderId", razorpayOrderId,
            "amount",          amountInPaise,
            "currency",        currency,
            "keyId",           keyId             // frontend needs this for Razorpay checkout
        );
    }

    // ── Verify Payment (HMAC-SHA256) ──────────────────────

    @Transactional
    public Payment verifyPayment(VerifyPaymentRequest req) {
        Payment payment = paymentRepository.findByRazorpayOrderId(req.getRazorpayOrderId())
            .orElseThrow(() -> new PaymentException(
                "Payment not found for Razorpay order: " + req.getRazorpayOrderId()));

        // Already processed — idempotent guard
        if (payment.getStatus() == PaymentStatus.PAID) {
            log.info("Payment {} already verified — skipping", req.getRazorpayPaymentId());
            return payment;
        }

        boolean valid = verifyHmacSignature(
            req.getRazorpayOrderId() + "|" + req.getRazorpayPaymentId(),
            req.getRazorpaySignature()
        );

        if (valid) {
            payment.setStatus(PaymentStatus.PAID);
            payment.setRazorpayPaymentId(req.getRazorpayPaymentId());
            payment.setRazorpaySignature(req.getRazorpaySignature());
            payment.setPaidAt(Instant.now());
            payment = paymentRepository.save(payment);
            eventProducer.publishPaymentSuccess(payment);
            log.info("Payment verified successfully for order {}", payment.getOrderId());
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason("Signature verification failed");
            payment = paymentRepository.save(payment);
            eventProducer.publishPaymentFailed(payment);
            log.warn("Payment signature verification FAILED for order {}", payment.getOrderId());
            throw new PaymentException("Payment signature verification failed — possible tampering detected");
        }

        return payment;
    }

    // ── Initiate Refund ───────────────────────────────────

    @Transactional
    public Payment initiateRefund(UUID orderId, BigDecimal amount, String reason) {
        Payment payment = paymentRepository.findByOrderId(orderId)
            .orElseThrow(() -> new PaymentException("No payment found for order: " + orderId));

        if (payment.getStatus() != PaymentStatus.PAID) {
            throw new PaymentException("Cannot refund a payment with status: " + payment.getStatus());
        }
        if (payment.getRazorpayPaymentId() == null) {
            throw new PaymentException("No Razorpay payment ID on record — cannot refund");
        }

        long refundPaise = amount.multiply(BigDecimal.valueOf(100)).longValue();
        JSONObject refundOptions = new JSONObject();
        refundOptions.put("amount", refundPaise);
        if (reason != null) refundOptions.put("notes", new JSONObject(Map.of("reason", reason)));

        com.razorpay.Refund refund;
        try {
            refund = razorpayClient.payments.refund(payment.getRazorpayPaymentId(), refundOptions);
        } catch (RazorpayException e) {
            log.error("Razorpay refund failed for payment {}: {}", payment.getRazorpayPaymentId(), e.getMessage());
            throw new PaymentException("Refund failed: " + e.getMessage());
        }

        payment.setRazorpayRefundId(refund.get("id"));
        payment.setRefundAmount(amount);
        payment.setRefundReason(reason);
        payment.setRefundedAt(Instant.now());
        payment.setStatus(amount.compareTo(payment.getAmount()) >= 0
            ? PaymentStatus.REFUNDED
            : PaymentStatus.PARTIALLY_REFUNDED);

        payment = paymentRepository.save(payment);
        eventProducer.publishPaymentRefunded(payment);
        return payment;
    }

    // ── Queries ───────────────────────────────────────────

    @Transactional(readOnly = true)
    public Payment getPaymentByOrderId(UUID orderId) {
        return paymentRepository.findByOrderId(orderId)
            .orElseThrow(() -> new PaymentException("Payment not found for order: " + orderId));
    }

    @Transactional(readOnly = true)
    public Page<Payment> getPaymentHistory(UUID userId, int page, int size) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(
            userId, PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPaymentStats(Instant from, Instant to) {
        long total      = paymentRepository.countTotal(from, to);
        long successful = paymentRepository.countSuccessful(from, to);
        long failed     = paymentRepository.countFailed(from, to);
        double successRate = total > 0 ? (successful * 100.0 / total) : 0.0;

        return Map.of(
            "totalTransactions",  total,
            "successfulPayments", successful,
            "failedPayments",     failed,
            "successRate",        Math.round(successRate * 100.0) / 100.0,
            "totalRevenue",       paymentRepository.sumSuccessfulRevenue(from, to),
            "totalRefunds",       paymentRepository.sumRefunds(from, to),
            "paymentMethodBreakdown", paymentRepository.countByPaymentMethod(from, to)
        );
    }

    // ── HMAC-SHA256 Verification ──────────────────────────

    public boolean verifyHmacSignature(String data, String expectedSignature) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(
                keySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKey);
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));

            StringBuilder hex = new StringBuilder();
            for (byte b : hash) hex.append(String.format("%02x", b));
            return hex.toString().equals(expectedSignature);
        } catch (Exception e) {
            log.error("HMAC verification error: {}", e.getMessage());
            return false;
        }
    }

    /** Lookup by PK — used by AdminPaymentController. */
    public Payment findById(UUID paymentId) {
        return paymentRepository.findById(paymentId)
            .orElseThrow(() -> new PaymentException("Payment not found: " + paymentId));
    }
}

