package com.peraxis.admin.repository;

import com.peraxis.admin.document.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;

@Repository
public interface AuditLogRepository extends MongoRepository<AuditLog, String> {

    Page<AuditLog> findByAdminIdOrderByCreatedAtDesc(String adminId, Pageable pageable);

    @Query("{ 'targetType': ?0, 'targetId': ?1 }")
    Page<AuditLog> findByTarget(String targetType, String targetId, Pageable pageable);

    @Query("{ $and: [ " +
           "  { $or: [ { 'adminId': { $exists: true } } ] }, " +
           "  { 'action': { $regex: ?0, $options: 'i' } }, " +
           "  { 'createdAt': { $gte: ?1, $lte: ?2 } } " +
           "] }")
    Page<AuditLog> findByActionAndDateRange(String action, Instant from, Instant to, Pageable pageable);

    Page<AuditLog> findByCreatedAtBetweenOrderByCreatedAtDesc(Instant from, Instant to, Pageable pageable);
}
