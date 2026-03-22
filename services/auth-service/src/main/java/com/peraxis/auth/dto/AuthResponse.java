package com.peraxis.auth.dto;

import lombok.*;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class AuthResponse {
    private String      accessToken;
    private String      refreshToken;
    private String      tokenType;   // "Bearer"
    private long        expiresIn;   // seconds until access token expiry
    private UserProfileDto user;
}
