package com.peraxis.admin.service;

import com.peraxis.admin.document.SupportTicket;
import com.peraxis.admin.document.SupportTicket.*;
import com.peraxis.admin.repository.SupportTicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class SupportTicketService {

    private final SupportTicketRepository repo;

    public Page<SupportTicket> getAllTickets(TicketStatus status, TicketPriority priority,
                                             String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt"));
        if (search != null && !search.isBlank()) return repo.searchTickets(search, pageable);
        if (status != null && priority != null) return repo.findByStatusAndPriority(status, priority, pageable);
        if (status != null) return repo.findByStatus(status, pageable);
        return repo.findAll(pageable);
    }

    public Optional<SupportTicket> getTicketById(String id) {
        return repo.findById(id);
    }

    public SupportTicket replyToTicket(String ticketId, String adminId, String adminName,
                                        String message, boolean isInternal) {
        SupportTicket ticket = repo.findById(ticketId)
            .orElseThrow(() -> new NoSuchElementException("Ticket not found: " + ticketId));

        SupportTicket.TicketMessage reply = SupportTicket.TicketMessage.builder()
            .id(UUID.randomUUID().toString())
            .senderId(adminId)
            .senderName(adminName)
            .senderRole("ADMIN")
            .message(message)
            .isInternal(isInternal)
            .sentAt(Instant.now())
            .build();

        if (ticket.getMessages() == null) ticket.setMessages(new ArrayList<>());
        ticket.getMessages().add(reply);
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticket.setUpdatedAt(Instant.now());
        return repo.save(ticket);
    }

    public SupportTicket updateStatus(String ticketId, TicketStatus status) {
        SupportTicket ticket = repo.findById(ticketId)
            .orElseThrow(() -> new NoSuchElementException("Ticket not found: " + ticketId));
        ticket.setStatus(status);
        ticket.setUpdatedAt(Instant.now());
        if (status == TicketStatus.RESOLVED) ticket.setResolvedAt(Instant.now());
        if (status == TicketStatus.CLOSED)   ticket.setClosedAt(Instant.now());
        return repo.save(ticket);
    }

    public SupportTicket assignTicket(String ticketId, String adminId, String adminName) {
        SupportTicket ticket = repo.findById(ticketId)
            .orElseThrow(() -> new NoSuchElementException("Ticket not found: " + ticketId));
        ticket.setAssignedAdminId(adminId);
        ticket.setAssignedAdminName(adminName);
        ticket.setUpdatedAt(Instant.now());
        return repo.save(ticket);
    }

    public SupportTicket updatePriority(String ticketId, TicketPriority priority) {
        SupportTicket ticket = repo.findById(ticketId)
            .orElseThrow(() -> new NoSuchElementException("Ticket not found: " + ticketId));
        ticket.setPriority(priority);
        ticket.setUpdatedAt(Instant.now());
        return repo.save(ticket);
    }

    public Map<String, Long> getTicketStats() {
        return Map.of(
            "open",       repo.countByStatus(TicketStatus.OPEN),
            "inProgress", repo.countByStatus(TicketStatus.IN_PROGRESS),
            "resolved",   repo.countByStatus(TicketStatus.RESOLVED),
            "closed",     repo.countByStatus(TicketStatus.CLOSED)
        );
    }
}
