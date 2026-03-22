package com.peraxis.user.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data @Builder
public class UserProfileResponse {
    private String id;
    private String email;
    private String name;
    private String phone;
    private String avatarUrl;
    private boolean emailVerified;
    private int loyaltyPoints;
    private Instant memberSince;
    private List<AddressResponse> addresses;
}
