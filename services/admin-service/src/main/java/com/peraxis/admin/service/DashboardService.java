package com.peraxis.admin.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.math.BigDecimal;
import java.util.*;

/**
 * Dashboard analytics — runs JPQL/native queries directly against the
 * shared PostgreSQL database (orders, users, payments, email_logs tables).
 *
 * All methods are read-only transactions.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardService {

    @PersistenceContext private EntityManager em;

    // ── Overview ──────────────────────────────────────────

    @Transactional(readOnly = true)
    public Map<String, Object> getOverview() {
        Instant todayStart     = LocalDate.now(ZoneOffset.UTC).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant yesterdayStart = todayStart.minusSeconds(86400);

        // Revenue figures
        BigDecimal todayRevenue     = queryDecimal("SELECT COALESCE(SUM(o.total_amount),0) FROM orders o WHERE o.created_at >= :start AND o.status NOT IN ('CANCELLED','FAILED')", todayStart);
        BigDecimal yesterdayRevenue = queryDecimal("SELECT COALESCE(SUM(o.total_amount),0) FROM orders o WHERE o.created_at >= :start AND o.created_at < :end AND o.status NOT IN ('CANCELLED','FAILED')", yesterdayStart, todayStart);

        // Order counts
        long todayOrders     = queryLong("SELECT COUNT(*) FROM orders WHERE created_at >= :start", todayStart);
        long yesterdayOrders = queryLong("SELECT COUNT(*) FROM orders WHERE created_at >= :start AND created_at < :end", yesterdayStart, todayStart);

        // User stats
        long totalUsers     = queryLong0("SELECT COUNT(*) FROM users");
        long newUsersToday  = queryLong("SELECT COUNT(*) FROM users WHERE created_at >= :start", todayStart);
        long newUsersWeek   = queryLong("SELECT COUNT(*) FROM users WHERE created_at >= :start", todayStart.minusSeconds(86400L * 7));

        // Order statuses
        long pendingOrders    = queryLong0("SELECT COUNT(*) FROM orders WHERE status = 'PENDING'");
        long processingOrders = queryLong0("SELECT COUNT(*) FROM orders WHERE status = 'PROCESSING'");

        // Recent data
        List<Map<String, Object>> recentOrders = queryList("""
            SELECT order_number, user_id, status, total_amount, created_at
            FROM orders ORDER BY created_at DESC LIMIT 10
            """);
        List<Map<String, Object>> recentUsers = queryList("""
            SELECT id, email, first_name, last_name, role, created_at
            FROM users ORDER BY created_at DESC LIMIT 10
            """);

        double revenueGrowth = yesterdayRevenue.compareTo(java.math.BigDecimal.ZERO) > 0
            ? todayRevenue.subtract(yesterdayRevenue).divide(yesterdayRevenue, 4, java.math.RoundingMode.HALF_UP)
              .multiply(java.math.BigDecimal.valueOf(100)).doubleValue()
            : 0.0;
        double orderGrowth = yesterdayOrders > 0
            ? ((double)(todayOrders - yesterdayOrders) / yesterdayOrders) * 100 : 0.0;

        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("todayRevenue",     todayRevenue);
        overview.put("yesterdayRevenue", yesterdayRevenue);
        overview.put("revenueGrowthPct", Math.round(revenueGrowth * 100.0) / 100.0);
        overview.put("todayOrders",      todayOrders);
        overview.put("yesterdayOrders",  yesterdayOrders);
        overview.put("orderGrowthPct",   Math.round(orderGrowth * 100.0) / 100.0);
        overview.put("totalUsers",       totalUsers);
        overview.put("newUsersToday",    newUsersToday);
        overview.put("newUsersThisWeek", newUsersWeek);
        overview.put("pendingOrders",    pendingOrders);
        overview.put("processingOrders", processingOrders);
        overview.put("recentOrders",     recentOrders);
        overview.put("recentUsers",      recentUsers);
        return overview;
    }

    // ── Revenue Chart ─────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getRevenueChart(String period) {
        Instant from = parsePeriod(period);
        @SuppressWarnings("unchecked")
        List<Object[]> rows = em.createNativeQuery("""
            SELECT DATE(created_at) AS day,
                   COALESCE(SUM(total_amount), 0) AS revenue,
                   COUNT(*) AS order_count
            FROM orders
            WHERE created_at >= :from
              AND status NOT IN ('CANCELLED','FAILED')
            GROUP BY DATE(created_at)
            ORDER BY day ASC
            """)
            .setParameter("from", from)
            .getResultList();
        return rows.stream().map(r -> Map.<String, Object>of(
            "date",       r[0].toString(),
            "revenue",    r[1],
            "orderCount", ((Number) r[2]).longValue()
        )).toList();
    }

    // ── Orders Chart ──────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getOrdersChart(String period) {
        Instant from = parsePeriod(period);
        @SuppressWarnings("unchecked")
        List<Object[]> rows = em.createNativeQuery("""
            SELECT DATE(created_at) AS day, COUNT(*) AS count
            FROM orders WHERE created_at >= :from
            GROUP BY DATE(created_at) ORDER BY day
            """)
            .setParameter("from", from)
            .getResultList();
        return rows.stream().map(r -> Map.<String, Object>of(
            "date",  r[0].toString(),
            "count", ((Number) r[1]).longValue()
        )).toList();
    }

    // ── Order Status Distribution ─────────────────────────

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getOrderStatusDistribution() {
        @SuppressWarnings("unchecked")
        List<Object[]> rows = em.createNativeQuery(
            "SELECT status, COUNT(*) FROM orders GROUP BY status ORDER BY COUNT(*) DESC")
            .getResultList();
        return rows.stream().map(r -> Map.<String, Object>of(
            "status", r[0], "count", ((Number) r[1]).longValue()
        )).toList();
    }

    // ── User Growth ──────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getUserGrowth(String period) {
        Instant from = parsePeriod(period);
        @SuppressWarnings("unchecked")
        List<Object[]> rows = em.createNativeQuery("""
            SELECT DATE(created_at) AS day, COUNT(*) AS new_users
            FROM users WHERE created_at >= :from
            GROUP BY DATE(created_at) ORDER BY day
            """)
            .setParameter("from", from)
            .getResultList();
        return rows.stream().map(r -> Map.<String, Object>of(
            "date", r[0].toString(), "newUsers", ((Number) r[1]).longValue()
        )).toList();
    }

    // ── Hourly Traffic ────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getHourlyTraffic() {
        @SuppressWarnings("unchecked")
        List<Object[]> rows = em.createNativeQuery("""
            SELECT EXTRACT(HOUR FROM created_at) AS hour,
                   COUNT(*) AS order_count,
                   COALESCE(SUM(total_amount), 0) AS revenue
            FROM orders
            WHERE created_at >= NOW() - INTERVAL '30 days'
              AND status NOT IN ('CANCELLED','FAILED')
            GROUP BY EXTRACT(HOUR FROM created_at)
            ORDER BY hour
            """)
            .getResultList();
        return rows.stream().map(r -> Map.<String, Object>of(
            "hour",       ((Number) r[0]).intValue(),
            "orderCount", ((Number) r[1]).longValue(),
            "revenue",    r[2]
        )).toList();
    }

    // ── Top Products ──────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getTopProducts(int limit) {
        @SuppressWarnings("unchecked")
        List<Object[]> rows = em.createNativeQuery("""
            SELECT oi.product_id, oi.product_name,
                   SUM(oi.quantity) AS total_sold,
                   SUM(oi.total_price) AS total_revenue
            FROM order_items oi
            JOIN orders o ON oi.order_id = o.id
            WHERE o.status NOT IN ('CANCELLED','FAILED')
            GROUP BY oi.product_id, oi.product_name
            ORDER BY total_revenue DESC
            LIMIT :limit
            """)
            .setParameter("limit", limit)
            .getResultList();
        return rows.stream().map(r -> Map.<String, Object>of(
            "productId",    r[0],
            "productName",  r[1],
            "totalSold",    ((Number) r[2]).longValue(),
            "totalRevenue", r[3]
        )).toList();
    }

    // ── Payment Method Breakdown ──────────────────────────

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getPaymentMethodBreakdown() {
        @SuppressWarnings("unchecked")
        List<Object[]> rows = em.createNativeQuery("""
            SELECT payment_method, COUNT(*) AS count,
                   COALESCE(SUM(amount), 0) AS total
            FROM payments
            WHERE status = 'PAID'
            GROUP BY payment_method
            ORDER BY total DESC
            """)
            .getResultList();
        return rows.stream().map(r -> Map.<String, Object>of(
            "method", r[0] != null ? r[0] : "Other",
            "count",  ((Number) r[1]).longValue(),
            "total",  r[2]
        )).toList();
    }

    // ── Email Stats ───────────────────────────────────────

    @Transactional(readOnly = true)
    public Map<String, Object> getEmailStats() {
        @SuppressWarnings("unchecked")
        List<Object[]> rows = em.createNativeQuery("""
            SELECT status, COUNT(*) FROM email_logs
            WHERE created_at >= NOW() - INTERVAL '30 days'
            GROUP BY status
            """)
            .getResultList();
        Map<String, Long> statusMap = new HashMap<>();
        long total = 0;
        for (Object[] r : rows) {
            long count = ((Number) r[1]).longValue();
            statusMap.put((String) r[0], count);
            total += count;
        }
        long sent   = statusMap.getOrDefault("SENT",   0L);
        long failed = statusMap.getOrDefault("FAILED",  0L);
        double deliveryRate = total > 0 ? (sent * 100.0 / total) : 0.0;

        return Map.of(
            "totalSent",    total,
            "delivered",    sent,
            "failed",       failed,
            "deliveryRate", Math.round(deliveryRate * 100.0) / 100.0 + "%",
            "statusBreakdown", statusMap
        );
    }

    // ── Helpers ───────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private java.math.BigDecimal queryDecimal(String sql, Object... params) {
        try {
            var q = em.createNativeQuery(sql);
            if (params.length >= 1) q.setParameter("start", params[0]);
            if (params.length >= 2) q.setParameter("end", params[1]);
            Object res = q.getSingleResult();
            if (res == null) return java.math.BigDecimal.ZERO;
            if (res instanceof java.math.BigDecimal bd) return bd;
            return new java.math.BigDecimal(res.toString());
        } catch (Exception e) { return java.math.BigDecimal.ZERO; }
    }

    private long queryLong(String sql, Object... params) {
        try {
            var q = em.createNativeQuery(sql);
            if (params.length >= 1) q.setParameter("start", params[0]);
            if (params.length >= 2) q.setParameter("end", params[1]);
            return ((Number) q.getSingleResult()).longValue();
        } catch (Exception e) { return 0L; }
    }

    private long queryLong0(String sql) {
        try { return ((Number) em.createNativeQuery(sql).getSingleResult()).longValue(); }
        catch (Exception e) { return 0L; }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> queryList(String sql) {
        try {
            // Returns raw Object[] rows; wrap per column heuristically
            List<Object[]> rows = em.createNativeQuery(sql).getResultList();
            return rows.stream().map(r -> {
                Map<String, Object> m = new LinkedHashMap<>();
                for (int i = 0; i < r.length; i++) m.put("col" + i, r[i]);
                return m;
            }).toList();
        } catch (Exception e) { return List.of(); }
    }

    private Instant parsePeriod(String period) {
        if (period == null) return Instant.now().minusSeconds(86400L * 7);
        return switch (period) {
            case "7d"  -> Instant.now().minusSeconds(86400L * 7);
            case "30d" -> Instant.now().minusSeconds(86400L * 30);
            case "90d" -> Instant.now().minusSeconds(86400L * 90);
            case "1y"  -> Instant.now().minusSeconds(86400L * 365);
            default    -> Instant.now().minusSeconds(86400L * 7);
        };
    }
}
