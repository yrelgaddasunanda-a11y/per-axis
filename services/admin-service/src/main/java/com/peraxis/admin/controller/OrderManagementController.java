package com.peraxis.admin.controller;

import com.peraxis.admin.service.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.io.StringWriter;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
@Tag(name = "Order Management", description = "Admin order listing, status updates, refunds, exports")
public class OrderManagementController {

    @PersistenceContext private EntityManager em;
    private final AuditLogService auditLogService;

    @GetMapping
    @Operation(summary = "List all orders with filters (status, date, userId)")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> listOrders(
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String userId,
        @RequestParam(required = false) String from,
        @RequestParam(required = false) String to,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        StringBuilder sql = new StringBuilder(
            "SELECT o.id, o.order_number, o.user_id, o.status, o.total_amount, o.created_at " +
            "FROM orders o WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();
        if (status != null && !status.isBlank()) { sql.append("AND o.status = :status "); params.put("status", status); }
        if (userId != null && !userId.isBlank()) { sql.append("AND o.user_id = :userId "); params.put("userId", UUID.fromString(userId)); }
        if (from != null) { sql.append("AND o.created_at >= :from "); params.put("from", Instant.parse(from)); }
        if (to != null)   { sql.append("AND o.created_at <= :to "); params.put("to", Instant.parse(to)); }
        sql.append("ORDER BY o.created_at DESC");

        var query = em.createNativeQuery(sql.toString());
        params.forEach(query::setParameter);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = query.setFirstResult(page * size).setMaxResults(size).getResultList();
        List<Map<String, Object>> orders = rows.stream().map(r -> Map.<String, Object>of(
            "id", r[0], "orderNumber", r[1], "userId", r[2],
            "status", r[3], "totalAmount", r[4], "createdAt", r[5]
        )).toList();

        return ResponseEntity.ok(Map.of("content", orders, "page", page, "size", size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Full order detail with items, shipping, payment")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getOrderDetail(@PathVariable String id) {
        @SuppressWarnings("unchecked")
        List<Object[]> orderRows = em.createNativeQuery(
            "SELECT o.id, o.order_number, o.user_id, o.status, o.subtotal, o.tax_amount, o.shipping_amount, " +
            "o.discount_amount, o.total_amount, o.tracking_number, o.tracking_url, o.created_at " +
            "FROM orders o WHERE o.id = :id")
            .setParameter("id", UUID.fromString(id)).getResultList();
        if (orderRows.isEmpty()) return ResponseEntity.notFound().build();
        Object[] o = orderRows.get(0);

        @SuppressWarnings("unchecked")
        List<Object[]> itemRows = em.createNativeQuery(
            "SELECT product_name, sku, quantity, unit_price, total_price FROM order_items WHERE order_id = :id")
            .setParameter("id", UUID.fromString(id)).getResultList();

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("id", o[0]); resp.put("orderNumber", o[1]); resp.put("userId", o[2]);
        resp.put("status", o[3]); resp.put("subtotal", o[4]); resp.put("taxAmount", o[5]);
        resp.put("shippingAmount", o[6]); resp.put("discountAmount", o[7]); resp.put("totalAmount", o[8]);
        resp.put("trackingNumber", o[9]); resp.put("trackingUrl", o[10]); resp.put("createdAt", o[11]);
        resp.put("items", itemRows.stream().map(r -> Map.of(
            "productName", r[0], "sku", r[1], "quantity", r[2], "unitPrice", r[3], "totalPrice", r[4]
        )).toList());
        return ResponseEntity.ok(resp);
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "Update order status with optional tracking info")
    @Transactional
    public ResponseEntity<Map<String, Object>> updateStatus(
        @PathVariable String id, @RequestBody Map<String, String> body,
        @AuthenticationPrincipal UserDetails principal, HttpServletRequest request) {
        String newStatus      = body.get("status");
        String trackingNumber = body.get("trackingNumber");
        String trackingUrl    = body.get("trackingUrl");
        em.createNativeQuery(
            "UPDATE orders SET status=:status, tracking_number=:tn, tracking_url=:tu, updated_at=NOW() WHERE id=:id")
            .setParameter("status", newStatus)
            .setParameter("tn", trackingNumber)
            .setParameter("tu", trackingUrl)
            .setParameter("id", UUID.fromString(id))
            .executeUpdate();
        auditLogService.log(principal.getUsername(), "", "UPDATE_ORDER_STATUS", "ORDER", id,
            "new status: " + newStatus, Map.of("status", newStatus), request);
        return ResponseEntity.ok(Map.of("message", "Order status updated", "orderId", id, "status", newStatus));
    }

    @PostMapping("/{id}/refund")
    @Operation(summary = "Initiate a refund for an order")
    @Transactional
    public ResponseEntity<Map<String, Object>> initiateRefund(
        @PathVariable String id, @RequestBody Map<String, Object> body,
        @AuthenticationPrincipal UserDetails principal, HttpServletRequest request) {
        Object amount = body.get("amount");
        String reason = (String) body.getOrDefault("reason", "Admin initiated refund");
        // Update order status and record refund details
        em.createNativeQuery("UPDATE orders SET status='REFUNDED', updated_at=NOW() WHERE id=:id")
            .setParameter("id", UUID.fromString(id)).executeUpdate();
        auditLogService.log(principal.getUsername(), "", "INITIATE_REFUND", "ORDER", id,
            "amount: " + amount + ", reason: " + reason,
            Map.of("amount", amount, "reason", reason), request);
        return ResponseEntity.ok(Map.of("message", "Refund initiated", "orderId", id, "amount", amount));
    }

    @GetMapping("/export")
    @Operation(summary = "Export orders to CSV for a date range")
    @Transactional(readOnly = true)
    public ResponseEntity<String> exportOrders(
        @RequestParam(defaultValue = "csv") String format,
        @RequestParam(required = false) String from,
        @RequestParam(required = false) String to) {
        Instant fromInst = from != null ? Instant.parse(from) : Instant.now().minusSeconds(86400L * 30);
        Instant toInst   = to   != null ? Instant.parse(to)   : Instant.now();

        @SuppressWarnings("unchecked")
        List<Object[]> rows = em.createNativeQuery(
            "SELECT order_number, user_id, status, total_amount, created_at FROM orders " +
            "WHERE created_at BETWEEN :from AND :to ORDER BY created_at DESC")
            .setParameter("from", fromInst).setParameter("to", toInst)
            .getResultList();

        StringWriter sw = new StringWriter();
        sw.write("order_number,user_id,status,total_amount,created_at\n");
        rows.forEach(r -> sw.write(String.join(",",
            Objects.toString(r[0], ""), Objects.toString(r[1], ""),
            Objects.toString(r[2], ""), Objects.toString(r[3], ""),
            Objects.toString(r[4], "")) + "\n"));

        return ResponseEntity.ok()
            .header("Content-Disposition", "attachment; filename=\"orders-export.csv\"")
            .header("Content-Type", "text/csv")
            .body(sw.toString());
    }

    @GetMapping("/invoice/{id}")
    @Operation(summary = "Generate invoice data for an order (PDF client-side rendering)")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> getInvoice(@PathVariable String id) {
        @SuppressWarnings("unchecked")
        List<Object[]> rows = em.createNativeQuery(
            "SELECT o.order_number, o.total_amount, o.created_at, o.status, " +
            "u.email, u.first_name, u.last_name " +
            "FROM orders o JOIN users u ON o.user_id = u.id WHERE o.id = :id")
            .setParameter("id", UUID.fromString(id)).getResultList();
        if (rows.isEmpty()) return ResponseEntity.notFound().build();
        Object[] r = rows.get(0);

        @SuppressWarnings("unchecked")
        List<Object[]> items = em.createNativeQuery(
            "SELECT product_name, quantity, unit_price, total_price FROM order_items WHERE order_id=:id")
            .setParameter("id", UUID.fromString(id)).getResultList();

        return ResponseEntity.ok(Map.of(
            "invoiceNumber",  "INV-" + r[0],
            "orderNumber",    r[0],
            "totalAmount",    r[1],
            "issuedAt",       r[2],
            "status",         r[3],
            "customerEmail",  r[4],
            "customerName",   r[5] + " " + r[6],
            "seller",         Map.of("name", "Peraxis", "email", "billing@peraxis.vaddinaveenkumar.dev"),
            "items",          items.stream().map(i -> Map.of(
                "name", i[0], "qty", i[1], "unitPrice", i[2], "total", i[3]
            )).toList()
        ));
    }
}
