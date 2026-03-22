package com.peraxis.payment.controller;

import com.peraxis.monitoring.annotation.AuditLog;
import com.peraxis.payment.dto.InitiatePaymentRequest;
import com.peraxis.payment.dto.VerifyPaymentRequest;
import com.peraxis.payment.entity.Payment;
import com.peraxis.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Payment initiation and verification")
@SecurityRequirement(name = "bearerAuth")
public class PaymentController {

    private final PaymentService paymentService;

    /**
     * Step 1: Create a Razorpay Order and get the key + razorpayOrderId needed
     * by the frontend Razorpay checkout SDK.
     */
    @PostMapping("/initiate")
    @Operation(summary = "Initiate payment — creates Razorpay order and returns checkout details")
    @AuditLog(action = "PAYMENT_INITIATED", entityType = "PAYMENT", entityIdExpr = "#req.orderId.toString()")
    public ResponseEntity<Map<String, Object>> initiatePayment(
        @Valid @RequestBody InitiatePaymentRequest req,
        @AuthenticationPrincipal UserDetails principal
    ) {
        UUID userId = UUID.fromString(principal.getUsername());
        return ResponseEntity.ok(paymentService.initiatePayment(req.getOrderId(), userId, req.getAmount()));
    }

    /**
     * Step 2 (client-side): After the user completes Razorpay checkout,
     * frontend sends back the three Razorpay IDs for server-side HMAC verification.
     */
    @PostMapping("/verify")
    @Operation(summary = "Verify payment signature (HMAC-SHA256)")
    @AuditLog(action = "PAYMENT_SUCCESS", entityType = "PAYMENT", entityIdExpr = "#req.razorpayOrderId")
    public ResponseEntity<Payment> verifyPayment(
        @Valid @RequestBody VerifyPaymentRequest req
    ) {
        return ResponseEntity.ok(paymentService.verifyPayment(req));
    }

    @GetMapping("/order/{orderId}")
    @Operation(summary = "Get payment by order ID")
    public ResponseEntity<Payment> getByOrderId(@PathVariable UUID orderId) {
        return ResponseEntity.ok(paymentService.getPaymentByOrderId(orderId));
    }

    @GetMapping("/history")
    @Operation(summary = "Get user's payment history (paginated)")
    public ResponseEntity<Page<Payment>> getHistory(
        @AuthenticationPrincipal UserDetails principal,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        UUID userId = UUID.fromString(principal.getUsername());
        return ResponseEntity.ok(paymentService.getPaymentHistory(userId, page, size));
    }
}
