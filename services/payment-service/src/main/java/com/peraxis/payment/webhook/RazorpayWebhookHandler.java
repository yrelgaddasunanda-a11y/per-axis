package com.peraxis.payment.webhook;

import com.peraxis.payment.entity.Payment;
import com.peraxis.payment.entity.Payment.PaymentStatus;
import com.peraxis.payment.repository.PaymentRepository;
import com.peraxis.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;

/**
 * Razorpay Webhook Handler.
 *
 * Razorpay POSTs JSON events and sets X-Razorpay-Signature with an
 * HMAC-SHA256 of the raw body using the webhook secret.
 *
 * This handler:
 *  1. Verifies the X-Razorpay-Signature against the raw bytes
 *  2. Routes to the appropriate payment record by razorpay_order_id / razorpay_payment_id
 *  3. Applies idempotent processing (lastWebhookEvent check)
 *  4. Publishes Kafka events via PaymentService
 */
@Slf4j
@RestController
@RequestMapping("/api/payments/webhook")
@RequiredArgsConstructor
public class RazorpayWebhookHandler {

    private final PaymentService     paymentService;
    private final PaymentRepository  paymentRepository;

    @Value("${razorpay.webhook-secret}") private String webhookSecret;

    @PostMapping
    public ResponseEntity<String> handleWebhook(
        @RequestHeader("X-Razorpay-Signature") String signature,
        @RequestBody String rawBody
    ) {
        if (!verifyWebhookSignature(rawBody, signature)) {
            log.warn("Razorpay webhook signature verification failed — ignoring request");
            return ResponseEntity.status(400).body("Invalid signature");
        }

        JSONObject event   = new JSONObject(rawBody);
        String     eventType = event.getString("event");
        JSONObject payload = event.optJSONObject("payload");

        log.info("Razorpay webhook received: {}", eventType);

        try {
            switch (eventType) {
                case "payment.captured"   -> handlePaymentCaptured(payload, eventType);
                case "payment.failed"     -> handlePaymentFailed(payload, eventType);
                case "refund.created"     -> handleRefundCreated(payload, eventType);
                case "refund.processed"   -> handleRefundProcessed(payload, eventType);
                default                   -> log.debug("Unhandled webhook event: {}", eventType);
            }
        } catch (Exception e) {
            log.error("Error processing webhook {}: {}", eventType, e.getMessage(), e);
            // Return 200 to prevent Razorpay from retrying — we've logged the failure
        }

        return ResponseEntity.ok("OK");
    }

    // ── payment.captured ──────────────────────────────────

    private void handlePaymentCaptured(JSONObject payload, String eventType) {
        JSONObject paymentEntity = payload.getJSONObject("payment").getJSONObject("entity");
        String razorpayPaymentId = paymentEntity.getString("id");
        String razorpayOrderId   = paymentEntity.getString("order_id");
        String method            = paymentEntity.optString("method", "unknown");

        Optional<Payment> opt = paymentRepository.findByRazorpayOrderId(razorpayOrderId);
        if (opt.isEmpty()) {
            log.warn("payment.captured — no payment found for razorpay order: {}", razorpayOrderId);
            return;
        }

        Payment payment = opt.get();

        // Idempotency: skip if already processed this event
        if (eventType.equals(payment.getLastWebhookEvent()) || payment.getStatus() == PaymentStatus.PAID) {
            log.info("payment.captured already processed for order {} — skipping", razorpayOrderId);
            return;
        }

        payment.setStatus(PaymentStatus.PAID);
        payment.setRazorpayPaymentId(razorpayPaymentId);
        payment.setPaymentMethod(method);
        payment.setPaidAt(Instant.now());
        payment.setLastWebhookEvent(eventType);
        paymentRepository.save(payment);

        // Re-use service to publish Kafka event (avoids duplicate code)
        paymentService.getEventProducer().publishPaymentSuccess(payment);
        log.info("payment.captured processed for order {}", payment.getOrderId());
    }

    // ── payment.failed ────────────────────────────────────

    private void handlePaymentFailed(JSONObject payload, String eventType) {
        JSONObject paymentEntity = payload.getJSONObject("payment").getJSONObject("entity");
        String razorpayOrderId   = paymentEntity.getString("order_id");
        String errorDescription  = paymentEntity
            .optJSONObject("error_description") != null
            ? paymentEntity.getString("error_description") : "Payment failed";

        paymentRepository.findByRazorpayOrderId(razorpayOrderId).ifPresent(payment -> {
            if (payment.getStatus() == PaymentStatus.FAILED ||
                eventType.equals(payment.getLastWebhookEvent())) return;

            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(errorDescription);
            payment.setLastWebhookEvent(eventType);
            paymentRepository.save(payment);
            paymentService.getEventProducer().publishPaymentFailed(payment);
            log.info("payment.failed processed for order {}", payment.getOrderId());
        });
    }

    // ── refund.created ────────────────────────────────────

    private void handleRefundCreated(JSONObject payload, String eventType) {
        JSONObject refundEntity  = payload.getJSONObject("refund").getJSONObject("entity");
        String razorpayRefundId  = refundEntity.getString("id");
        String razorpayPaymentId = refundEntity.getString("payment_id");
        long   refundPaise       = refundEntity.getLong("amount");

        paymentRepository.findByRazorpayPaymentId(razorpayPaymentId).ifPresent(payment -> {
            if (eventType.equals(payment.getLastWebhookEvent())) return;

            payment.setRazorpayRefundId(razorpayRefundId);
            payment.setRefundAmount(BigDecimal.valueOf(refundPaise).divide(BigDecimal.valueOf(100)));
            payment.setRefundedAt(Instant.now());
            payment.setLastWebhookEvent(eventType);
            paymentRepository.save(payment);
            log.info("refund.created recorded for payment {}", razorpayPaymentId);
        });
    }

    // ── refund.processed ──────────────────────────────────

    private void handleRefundProcessed(JSONObject payload, String eventType) {
        JSONObject refundEntity  = payload.getJSONObject("refund").getJSONObject("entity");
        String razorpayPaymentId = refundEntity.getString("payment_id");
        long   refundPaise       = refundEntity.getLong("amount");

        paymentRepository.findByRazorpayPaymentId(razorpayPaymentId).ifPresent(payment -> {
            if (eventType.equals(payment.getLastWebhookEvent())) return;

            boolean isFullRefund = payment.getAmount()
                .compareTo(BigDecimal.valueOf(refundPaise).divide(BigDecimal.valueOf(100))) <= 0;
            payment.setStatus(isFullRefund ? PaymentStatus.REFUNDED : PaymentStatus.PARTIALLY_REFUNDED);
            payment.setLastWebhookEvent(eventType);
            paymentRepository.save(payment);
            paymentService.getEventProducer().publishPaymentRefunded(payment);
            log.info("refund.processed for payment {}", razorpayPaymentId);
        });
    }

    // ── HMAC-SHA256 verification using webhookSecret ──────

    private boolean verifyWebhookSignature(String rawBody, String signature) {
        try {
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(
                webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(rawBody.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) hex.append(String.format("%02x", b));
            return hex.toString().equals(signature);
        } catch (Exception e) {
            log.error("Webhook HMAC verification error: {}", e.getMessage());
            return false;
        }
    }
}
