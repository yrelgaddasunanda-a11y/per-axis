package com.peraxis.payment.controller;

import com.peraxis.payment.entity.Payment;
import com.peraxis.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/payments")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin - Payments", description = "Admin payment management")
@SecurityRequirement(name = "bearerAuth")
public class AdminPaymentController {

    private final PaymentService paymentService;

    @PostMapping("/{paymentId}/refund")
    @Operation(summary = "Initiate refund for a payment")
    public ResponseEntity<Payment> refund(
        @PathVariable UUID paymentId,
        @RequestParam BigDecimal amount,
        @RequestParam(required = false) String reason
    ) {
        Payment payment = paymentService.findById(paymentId);
        return ResponseEntity.ok(paymentService.initiateRefund(
            payment.getOrderId(), amount, reason));
    }

    @PostMapping("/order/{orderId}/refund")
    @Operation(summary = "Initiate refund by order ID")
    public ResponseEntity<Payment> refundByOrder(
        @PathVariable UUID orderId,
        @RequestParam BigDecimal amount,
        @RequestParam(required = false) String reason
    ) {
        return ResponseEntity.ok(paymentService.initiateRefund(orderId, amount, reason));
    }

    @GetMapping("/stats")
    @Operation(summary = "Get payment stats for a date range (revenue, success rate, method breakdown)")
    public ResponseEntity<Map<String, Object>> getStats(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        Instant fromInst = from != null ? from.atStartOfDay(java.time.ZoneOffset.UTC).toInstant()
                                        : Instant.now().minusSeconds(86400 * 30);
        Instant toInst   = to   != null ? to.atStartOfDay(java.time.ZoneOffset.UTC).toInstant()
                                        : Instant.now();
        return ResponseEntity.ok(paymentService.getPaymentStats(fromInst, toInst));
    }
}
