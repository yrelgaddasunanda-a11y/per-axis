package com.peraxis.user.kafka;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Mirrors the Kafka event published by auth-service when a user registers.
 * Topic: user.registered
 */
@Data @NoArgsConstructor @AllArgsConstructor
public class UserRegisteredEvent {
    private String userId;
    private String email;
    private String name;
    private String provider;   // LOCAL | GOOGLE
}
