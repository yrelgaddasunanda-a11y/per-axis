package com.peraxis.user.kafka;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Mirrors the Kafka event published by auth-service when email is verified.
 * Topic: user.verified
 */
@Data @NoArgsConstructor @AllArgsConstructor
public class UserVerifiedEvent {
    private String userId;
    private String email;
}
