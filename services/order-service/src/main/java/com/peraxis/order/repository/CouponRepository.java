package com.peraxis.order.repository;

import com.peraxis.order.entity.Coupon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CouponRepository extends JpaRepository<Coupon, UUID> {

    Optional<Coupon> findByCode(String code);

    @Query("""
        SELECT c FROM Coupon c
        WHERE c.code = :code
          AND c.isActive = true
          AND c.validFrom <= :now
          AND (c.validUntil IS NULL OR c.validUntil > :now)
          AND (c.maxUses IS NULL OR c.usesCount < c.maxUses)
        """)
    Optional<Coupon> findActiveByCode(@Param("code") String code, @Param("now") Instant now);

    @Modifying
    @Transactional
    @Query("UPDATE Coupon c SET c.usesCount = c.usesCount + 1 WHERE c.code = :code")
    void incrementUsage(@Param("code") String code);
}
