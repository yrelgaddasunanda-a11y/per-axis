package com.peraxis.user.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data @Builder
public class UserStatsResponse {
    private int totalOrders;
    private double totalSpent;
    private int loyaltyPoints;
    private Instant memberSince;
}

