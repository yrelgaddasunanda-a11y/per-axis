package com.peraxis.payment.dto;

import lombok.Data;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;

@Data
public class InitiatePaymentRequest {
    @NotNull
    private UUID orderId;

    @NotNull @DecimalMin("1.00")
    private BigDecimal amount;
}
