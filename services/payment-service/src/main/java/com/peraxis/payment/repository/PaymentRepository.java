package com.peraxis.payment.repository;

import com.peraxis.payment.entity.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByOrderId(UUID orderId);

    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);

    Optional<Payment> findByRazorpayPaymentId(String razorpayPaymentId);

    Page<Payment> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    // ── Admin stats ───────────────────────────────────────

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.status = 'PAID' AND p.createdAt BETWEEN :from AND :to")
    BigDecimal sumSuccessfulRevenue(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT COUNT(p) FROM Payment p WHERE p.status = 'PAID' AND p.createdAt BETWEEN :from AND :to")
    long countSuccessful(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT COUNT(p) FROM Payment p WHERE p.status = 'FAILED' AND p.createdAt BETWEEN :from AND :to")
    long countFailed(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT COUNT(p) FROM Payment p WHERE p.createdAt BETWEEN :from AND :to")
    long countTotal(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT p.paymentMethod, COUNT(p) FROM Payment p WHERE p.status = 'PAID' AND p.createdAt BETWEEN :from AND :to GROUP BY p.paymentMethod")
    List<Object[]> countByPaymentMethod(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT COALESCE(SUM(p.refundAmount), 0) FROM Payment p WHERE p.refundAmount IS NOT NULL AND p.createdAt BETWEEN :from AND :to")
    BigDecimal sumRefunds(@Param("from") Instant from, @Param("to") Instant to);
}
