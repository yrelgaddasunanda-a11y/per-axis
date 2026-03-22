package com.peraxis.auth.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data public class VerifyEmailRequest {
    @NotBlank(message = "Verification token is required")
    private String token;
}
