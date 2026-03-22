package com.peraxis.order.controller;

import com.peraxis.order.service.CouponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/coupons")
@RequiredArgsConstructor
@Tag(name = "Coupons", description = "Coupon validation endpoint")
public class CouponController {

    private final CouponService couponService;

    @PostMapping("/validate")
    @Operation(summary = "Validate a coupon code and preview discount")
    public ResponseEntity<Map<String, Object>> validateCoupon(
        @RequestParam String code,
        @RequestParam BigDecimal subtotal,
        @AuthenticationPrincipal UserDetails principal
    ) {
        UUID userId = UUID.fromString(principal.getUsername());
        var coupon  = couponService.validateCoupon(code, userId, subtotal);
        BigDecimal discount = coupon.calculateDiscount(subtotal);

        return ResponseEntity.ok(Map.of(
            "valid",        true,
            "code",         coupon.getCode(),
            "description",  coupon.getDescription(),
            "discountType", coupon.getDiscountType(),
            "discountValue",coupon.getDiscountValue(),
            "discountAmount", discount,
            "finalSubtotal",  subtotal.subtract(discount)
        ));
    }
}
