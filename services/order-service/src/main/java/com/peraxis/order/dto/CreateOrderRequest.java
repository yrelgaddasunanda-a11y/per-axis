package com.peraxis.order.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.List;

@Data
public class CreateOrderRequest {

    @NotNull(message = "Shipping address is required")
    private ShippingAddress shippingAddress;

    private String couponCode;

    @NotEmpty(message = "Order must have at least one item")
    private List<OrderItemRequest> items;

    private String customerNotes;

    @NotBlank(message = "Payment method is required")
    private String paymentMethod;   // RAZORPAY, COD, WALLET

    @Data
    public static class ShippingAddress {
        @NotBlank private String fullName;
        @NotBlank private String phone;
        @NotBlank private String addressLine1;
        private String addressLine2;
        @NotBlank private String city;
        @NotBlank private String state;
        @NotBlank @Pattern(regexp = "\\d{6}") private String pincode;
        @NotBlank private String country;
    }

    @Data
    public static class OrderItemRequest {
        @NotBlank private String  productId;
        private             String  variantId;
        @NotNull @Min(1)   private Integer quantity;
        @NotBlank private String  productName;
        private             String  productImage;
        private             String  productSlug;
        private             String  variantName;
        private             String  sku;
        @NotNull @DecimalMin("0.01") private java.math.BigDecimal unitPrice;
    }
}
