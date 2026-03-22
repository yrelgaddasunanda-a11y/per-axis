package com.peraxis.admin.repository;

import com.peraxis.admin.document.SupportTicket;
import com.peraxis.admin.document.SupportTicket.TicketStatus;
import com.peraxis.admin.document.SupportTicket.TicketPriority;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SupportTicketRepository extends MongoRepository<SupportTicket, String> {

    Page<SupportTicket> findByStatus(TicketStatus status, Pageable pageable);
    Page<SupportTicket> findByStatusAndPriority(TicketStatus status, TicketPriority priority, Pageable pageable);
    Page<SupportTicket> findByAssignedAdminId(String adminId, Pageable pageable);
    Page<SupportTicket> findByUserId(String userId, Pageable pageable);
    long countByStatus(TicketStatus status);

    @Query("{ $or: [ { 'userEmail': { $regex: ?0, $options: 'i' } }, { 'subject': { $regex: ?0, $options: 'i' } } ] }")
    Page<SupportTicket> searchTickets(String query, Pageable pageable);
}
