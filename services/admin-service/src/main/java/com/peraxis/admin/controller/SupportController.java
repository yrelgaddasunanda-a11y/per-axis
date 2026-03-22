package com.peraxis.admin.controller;

import com.peraxis.admin.document.SupportTicket;
import com.peraxis.admin.document.SupportTicket.*;
import com.peraxis.admin.service.AuditLogService;
import com.peraxis.admin.service.SupportTicketService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/admin/support")
@RequiredArgsConstructor
@Tag(name = "Support Tickets", description = "Admin support ticket management")
public class SupportController {

    private final SupportTicketService ticketService;
    private final AuditLogService      auditLogService;

    @GetMapping("/tickets")
    @Operation(summary = "List all tickets with status/priority filter and search")
    public ResponseEntity<Page<SupportTicket>> listTickets(
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String priority,
        @RequestParam(required = false) String search,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        TicketStatus   ts = status   != null ? TicketStatus.valueOf(status)     : null;
        TicketPriority tp = priority != null ? TicketPriority.valueOf(priority) : null;
        return ResponseEntity.ok(ticketService.getAllTickets(ts, tp, search, page, size));
    }

    @GetMapping("/tickets/{id}")
    @Operation(summary = "Get full ticket conversation including internal notes")
    public ResponseEntity<SupportTicket> getTicket(@PathVariable String id) {
        return ticketService.getTicketById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/tickets/{id}/reply")
    @Operation(summary = "Reply to a ticket — optionally as internal note (hidden from customer)")
    public ResponseEntity<SupportTicket> reply(
        @PathVariable String id,
        @RequestBody Map<String, Object> body,
        @AuthenticationPrincipal UserDetails principal,
        HttpServletRequest request) {
        String message    = (String) body.get("message");
        boolean isInternal = (Boolean) body.getOrDefault("isInternal", false);
        SupportTicket ticket = ticketService.replyToTicket(id,
            principal.getUsername(), principal.getUsername(), message, isInternal);
        auditLogService.log(principal.getUsername(), "", "REPLY_TICKET", "SUPPORT_TICKET", id,
            "isInternal: " + isInternal, null, request);
        return ResponseEntity.ok(ticket);
    }

    @PutMapping("/tickets/{id}/status")
    @Operation(summary = "Update ticket status (OPEN/IN_PROGRESS/RESOLVED/CLOSED)")
    public ResponseEntity<SupportTicket> updateStatus(
        @PathVariable String id, @RequestBody Map<String, String> body,
        @AuthenticationPrincipal UserDetails principal, HttpServletRequest request) {
        TicketStatus status = TicketStatus.valueOf(body.get("status"));
        SupportTicket ticket = ticketService.updateStatus(id, status);
        auditLogService.log(principal.getUsername(), "", "UPDATE_TICKET_STATUS", "SUPPORT_TICKET",
            id, "status: " + status, Map.of("status", status.name()), request);
        return ResponseEntity.ok(ticket);
    }

    @PutMapping("/tickets/{id}/assign")
    @Operation(summary = "Assign a ticket to an admin")
    public ResponseEntity<SupportTicket> assignTicket(
        @PathVariable String id, @RequestBody Map<String, String> body,
        @AuthenticationPrincipal UserDetails principal, HttpServletRequest request) {
        String adminId   = body.get("adminUserId");
        String adminName = body.getOrDefault("adminName", adminId);
        SupportTicket ticket = ticketService.assignTicket(id, adminId, adminName);
        auditLogService.log(principal.getUsername(), "", "ASSIGN_TICKET", "SUPPORT_TICKET",
            id, "assigned to: " + adminName, Map.of("adminId", adminId), request);
        return ResponseEntity.ok(ticket);
    }

    @PutMapping("/tickets/{id}/priority")
    @Operation(summary = "Change ticket priority (LOW/MEDIUM/HIGH/URGENT)")
    public ResponseEntity<SupportTicket> updatePriority(
        @PathVariable String id, @RequestBody Map<String, String> body,
        @AuthenticationPrincipal UserDetails principal, HttpServletRequest request) {
        TicketPriority priority = TicketPriority.valueOf(body.get("priority"));
        SupportTicket ticket = ticketService.updatePriority(id, priority);
        auditLogService.log(principal.getUsername(), "", "UPDATE_TICKET_PRIORITY", "SUPPORT_TICKET",
            id, "priority: " + priority, Map.of("priority", priority.name()), request);
        return ResponseEntity.ok(ticket);
    }

    @GetMapping("/stats")
    @Operation(summary = "Ticket status counts for dashboard widget")
    public ResponseEntity<Map<String, Long>> getStats() {
        return ResponseEntity.ok(ticketService.getTicketStats());
    }
}
