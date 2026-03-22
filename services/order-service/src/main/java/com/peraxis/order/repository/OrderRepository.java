package com.peraxis.order.repository;

import com.peraxis.order.entity.Order;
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
public interface OrderRepository extends JpaRepository<Order, UUID> {

    Optional<Order> findByOrderNumber(String orderNumber);

    Page<Order> findByUserId(UUID userId, Pageable pageable);

    Page<Order> findByUserIdAndStatus(UUID userId, Order.OrderStatus status, Pageable pageable);

    Page<Order> findByStatus(Order.OrderStatus status, Pageable pageable);

    /** Orders still PENDING and created before a given cutoff — used for auto-cancel job. */
    @Query("SELECT o FROM Order o WHERE o.status = 'PENDING' AND o.createdAt < :cutoff AND o.paymentId IS NULL")
    List<Order> findStalePendingOrders(@Param("cutoff") Instant cutoff);

    // ── Revenue aggregations for admin dashboard ──────────

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.status NOT IN ('CANCELLED', 'REFUNDED') AND o.createdAt BETWEEN :from AND :to")
    BigDecimal sumRevenue(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT COUNT(o) FROM Order o WHERE o.createdAt BETWEEN :from AND :to")
    long countOrders(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT COUNT(DISTINCT o.userId) FROM Order o WHERE o.createdAt BETWEEN :from AND :to")
    long countUniqueCustomers(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT COALESCE(AVG(o.totalAmount), 0) FROM Order o WHERE o.status NOT IN ('CANCELLED', 'REFUNDED') AND o.createdAt BETWEEN :from AND :to")
    BigDecimal averageOrderValue(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT o.status, COUNT(o) FROM Order o WHERE o.createdAt BETWEEN :from AND :to GROUP BY o.status")
    List<Object[]> countByStatus(@Param("from") Instant from, @Param("to") Instant to);
}
