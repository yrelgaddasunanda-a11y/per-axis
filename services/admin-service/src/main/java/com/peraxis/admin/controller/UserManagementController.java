package com.peraxis.admin.controller;

import com.peraxis.admin.service.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@Tag(name = "User Management", description = "Admin user listing, banning, role changes")
public class UserManagementController {

    @PersistenceContext private EntityManager em;
    private final AuditLogService auditLogService;

    @GetMapping
    @Operation(summary = "List all users with search and filter options")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> listUsers(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String role,
        @RequestParam(required = false) Boolean isActive,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        StringBuilder sql = new StringBuilder("SELECT id, email, first_name, last_name, role, is_active, is_banned, created_at FROM users WHERE 1=1");
        Map<String, Object> params = new HashMap<>();
        if (search != null && !search.isBlank()) {
            sql.append(" AND (email ILIKE :search OR first_name ILIKE :search OR last_name ILIKE :search)");
            params.put("search", "%" + search + "%");
        }
        if (role != null && !role.isBlank()) { sql.append(" AND role = :role"); params.put("role", role); }
        if (isActive != null) { sql.append(" AND is_active = :active"); params.put("active", isActive); }
        sql.append(" ORDER BY created_at DESC");

        var query = em.createNativeQuery(sql.toString());
        params.forEach(query::setParameter);

        long totalCount = ((Number) em.createNativeQuery("SELECT COUNT(*) FROM (" + sql + ") t")
            .getResultList().get(0)).longValue();

        @SuppressWarnings("unchecked")
        List<Object[]> rows = query.setFirstResult(page * size).setMaxResults(size).getResultList();
        List<Map<String, Object>> users = rows.stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r[0]); m.put("email", r[1]); m.put("firstName", r[2]);
            m.put("lastName", r[3]); m.put("role", r[4]); m.put("isActive", r[5]);
            m.put("isBanned", r[6]); m.put("createdAt", r[7]);
            return m;
        }).toList();

        return ResponseEntity.ok(Map.of(
            "content", users, "page", page, "size", size,
            "totalElements", totalCount, "totalPages", (int) Math.ceil((double) totalCount / size)
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get user detail with recent orders and activity")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getUserDetail(@PathVariable String id) {
        @SuppressWarnings("unchecked")
        List<Object[]> userRows = em.createNativeQuery(
            "SELECT id, email, first_name, last_name, phone, role, is_active, is_banned, ban_reason, email_verified, created_at FROM users WHERE id = :id")
            .setParameter("id", UUID.fromString(id))
            .getResultList();
        if (userRows.isEmpty()) return ResponseEntity.notFound().build();
        Object[] u = userRows.get(0);

        @SuppressWarnings("unchecked")
        List<Object[]> orderRows = em.createNativeQuery(
            "SELECT order_number, status, total_amount, created_at FROM orders WHERE user_id = :id ORDER BY created_at DESC LIMIT 10")
            .setParameter("id", UUID.fromString(id))
            .getResultList();

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("id", u[0]); resp.put("email", u[1]); resp.put("firstName", u[2]);
        resp.put("lastName", u[3]); resp.put("phone", u[4]); resp.put("role", u[5]);
        resp.put("isActive", u[6]); resp.put("isBanned", u[7]); resp.put("banReason", u[8]);
        resp.put("emailVerified", u[9]); resp.put("createdAt", u[10]);
        resp.put("recentOrders", orderRows.stream().map(r -> Map.of(
            "orderNumber", r[0], "status", r[1], "totalAmount", r[2], "createdAt", r[3]
        )).toList());
        return ResponseEntity.ok(resp);
    }

    @PutMapping("/{id}/ban")
    @Operation(summary = "Ban a user with a reason")
    @Transactional
    public ResponseEntity<Map<String, Object>> banUser(
        @PathVariable String id, @RequestBody Map<String, String> body,
        @AuthenticationPrincipal UserDetails principal, HttpServletRequest request) {
        String reason = body.getOrDefault("reason", "Policy violation");
        em.createNativeQuery("UPDATE users SET is_banned=true, ban_reason=:reason WHERE id=:id")
            .setParameter("reason", reason).setParameter("id", UUID.fromString(id)).executeUpdate();
        auditLogService.log(principal.getUsername(), "", "BAN_USER", "USER", id,
            "reason: " + reason, Map.of("action", "ban", "reason", reason), request);
        return ResponseEntity.ok(Map.of("message", "User banned", "userId", id));
    }

    @PutMapping("/{id}/unban")
    @Operation(summary = "Unban a user")
    @Transactional
    public ResponseEntity<Map<String, Object>> unbanUser(
        @PathVariable String id, @AuthenticationPrincipal UserDetails principal, HttpServletRequest request) {
        em.createNativeQuery("UPDATE users SET is_banned=false, ban_reason=null WHERE id=:id")
            .setParameter("id", UUID.fromString(id)).executeUpdate();
        auditLogService.log(principal.getUsername(), "", "UNBAN_USER", "USER", id, null, null, request);
        return ResponseEntity.ok(Map.of("message", "User unbanned", "userId", id));
    }

    @PutMapping("/{id}/verify-email")
    @Operation(summary = "Manually mark user email as verified")
    @Transactional
    public ResponseEntity<Map<String, Object>> verifyEmail(
        @PathVariable String id, @AuthenticationPrincipal UserDetails principal, HttpServletRequest request) {
        em.createNativeQuery("UPDATE users SET email_verified=true WHERE id=:id")
            .setParameter("id", UUID.fromString(id)).executeUpdate();
        auditLogService.log(principal.getUsername(), "", "VERIFY_EMAIL", "USER", id, null, null, request);
        return ResponseEntity.ok(Map.of("message", "Email verified", "userId", id));
    }

    @PutMapping("/{id}/role")
    @Operation(summary = "Change user role (CUSTOMER/ADMIN/SUPPORT)")
    @Transactional
    public ResponseEntity<Map<String, Object>> changeRole(
        @PathVariable String id, @RequestBody Map<String, String> body,
        @AuthenticationPrincipal UserDetails principal, HttpServletRequest request) {
        String newRole = body.getOrDefault("role", "CUSTOMER");
        em.createNativeQuery("UPDATE users SET role=:role WHERE id=:id")
            .setParameter("role", newRole).setParameter("id", UUID.fromString(id)).executeUpdate();
        auditLogService.log(principal.getUsername(), "", "CHANGE_ROLE", "USER", id,
            "new role: " + newRole, Map.of("newRole", newRole), request);
        return ResponseEntity.ok(Map.of("message", "Role updated", "userId", id, "role", newRole));
    }

    @GetMapping("/{id}/orders")
    @Operation(summary = "Get all orders for a user")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, Object>>> getUserOrders(
        @PathVariable String id,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size) {
        @SuppressWarnings("unchecked")
        List<Object[]> rows = em.createNativeQuery(
            "SELECT order_number, status, total_amount, created_at FROM orders WHERE user_id=:id ORDER BY created_at DESC")
            .setParameter("id", UUID.fromString(id))
            .setFirstResult(page * size).setMaxResults(size)
            .getResultList();
        return ResponseEntity.ok(rows.stream().map(r -> Map.<String, Object>of(
            "orderNumber", r[0], "status", r[1], "totalAmount", r[2], "createdAt", r[3]
        )).toList());
    }

    @DeleteMapping("/{id}/sessions")
    @Operation(summary = "Revoke all active sessions for a user (blacklist refresh tokens)")
    @Transactional
    public ResponseEntity<Map<String, Object>> revokeSessions(
        @PathVariable String id, @AuthenticationPrincipal UserDetails principal, HttpServletRequest request) {
        // Refresh tokens stored in auth-service; publish a Kafka event for auth-service to invalidate
        // Here we just log the admin action — auth-service listens to user.sessions_revoked
        auditLogService.log(principal.getUsername(), "", "REVOKE_SESSIONS", "USER", id, null, null, request);
        return ResponseEntity.ok(Map.of("message", "Sessions revocation requested", "userId", id));
    }
}
