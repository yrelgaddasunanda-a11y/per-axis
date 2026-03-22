package com.peraxis.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GoogleOAuthRequest {
    @NotBlank(message = "Google token is required")
    private String googleToken;  // ID token from Google Sign-In
}
