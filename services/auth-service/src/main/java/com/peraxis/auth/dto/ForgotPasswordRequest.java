package com.peraxis.auth.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data public class ForgotPasswordRequest {
    @NotBlank @Email(message = "Must be a valid email")
    private String email;
}
