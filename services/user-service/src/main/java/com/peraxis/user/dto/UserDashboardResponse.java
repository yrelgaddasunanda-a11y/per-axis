package com.peraxis.user.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data @Builder
public class UserDashboardResponse {
    private UserProfileResponse profile;
    private UserStatsResponse stats;
    private int wishlistCount;
    private int unreadNotifications;
    private List<RecentOrderSummary> recentOrders;

    @Data @Builder
    public static class RecentOrderSummary {
        private String orderId;
        private String status;
        private double total;
        private int itemCount;
        private String createdAt;
    }
}
