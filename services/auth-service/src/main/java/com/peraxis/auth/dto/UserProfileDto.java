package com.peraxis.auth.dto;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class UserProfileDto {
    private UUID    id;
    private String  email;
    private String  firstName;
    private String  lastName;
    private String  phone;
    private String  role;
    private boolean emailVerified;
    private String  avatarUrl;
    private Instant lastLoginAt;
    private Instant createdAt;
}
