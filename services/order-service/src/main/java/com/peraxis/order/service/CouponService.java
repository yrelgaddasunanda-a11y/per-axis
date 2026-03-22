package com.peraxis.order.service;

import com.peraxis.order.entity.Coupon;
import com.peraxis.order.exception.CouponException;
import com.peraxis.order.repository.CouponRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponRepository couponRepository;

    // ── Validate ──────────────────────────────────────────

    @Transactional(readOnly = true)
    public Coupon validateCoupon(String code, UUID userId, BigDecimal subtotal) {
        Coupon coupon = couponRepository.findActiveByCode(code.toUpperCase().trim(), Instant.now())
            .orElseThrow(() -> new CouponException("Coupon '" + code + "' is invalid or expired"));

        if (coupon.getMinOrderAmount() != null
            && subtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
            throw new CouponException("Minimum order amount for this coupon is ₹" + coupon.getMinOrderAmount());
        }

        return coupon;
    }

    /** Calculate discount without mutating any state — used for preview. */
    public BigDecimal calculateDiscount(String code, BigDecimal subtotal) {
        return couponRepository.findActiveByCode(code.toUpperCase().trim(), Instant.now())
            .map(c -> c.calculateDiscount(subtotal))
            .orElse(BigDecimal.ZERO);
    }

    // ── Increment Usage ───────────────────────────────────

    @Transactional
    public void incrementCouponUsage(String code) {
        couponRepository.incrementUsage(code.toUpperCase().trim());
    }

    // ── Admin CRUD ────────────────────────────────────────

    @Transactional
    public Coupon createCoupon(Coupon coupon) {
        if (coupon.getCode() == null) throw new IllegalArgumentException("Code is required");
        coupon.setCode(coupon.getCode().toUpperCase().trim());
        return couponRepository.save(coupon);
    }

    @Transactional
    public Coupon updateCoupon(UUID id, Coupon updates) {
        Coupon existing = couponRepository.findById(id)
            .orElseThrow(() -> new CouponException("Coupon not found: " + id));
        existing.setDescription(updates.getDescription());
        existing.setDiscountType(updates.getDiscountType());
        existing.setDiscountValue(updates.getDiscountValue());
        existing.setMaxDiscountAmount(updates.getMaxDiscountAmount());
        existing.setMinOrderAmount(updates.getMinOrderAmount());
        existing.setMaxUses(updates.getMaxUses());
        existing.setValidFrom(updates.getValidFrom());
        existing.setValidUntil(updates.getValidUntil());
        existing.setActive(updates.isActive());
        return couponRepository.save(existing);
    }

    @Transactional
    public void deleteCoupon(UUID id) {
        Coupon coupon = couponRepository.findById(id)
            .orElseThrow(() -> new CouponException("Coupon not found: " + id));
        coupon.setActive(false);
        couponRepository.save(coupon);   // soft disable
    }

    public Coupon findByCode(String code) {
        return couponRepository.findByCode(code.toUpperCase().trim())
            .orElseThrow(() -> new CouponException("Coupon not found: " + code));
    }
}
