package com.peraxis.admin.service;

import com.peraxis.admin.document.AuditLog;
import com.peraxis.admin.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    @Async
    public void log(String adminId, String adminEmail,
                    String action, String targetType, String targetId,
                    String targetSummary, Map<String, Object> changePayload,
                    HttpServletRequest request) {
        auditLogRepository.save(AuditLog.builder()
            .adminId(adminId)
            .adminEmail(adminEmail)
            .action(action)
            .targetType(targetType)
            .targetId(targetId)
            .targetSummary(targetSummary)
            .changePayload(changePayload)
            .ipAddress(getClientIp(request))
            .userAgent(request != null ? request.getHeader("User-Agent") : null)
            .createdAt(Instant.now())
            .build());
    }

    public Page<AuditLog> getAuditTrail(String action, Instant from, Instant to, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        if (action != null && !action.isBlank()) {
            return auditLogRepository.findByActionAndDateRange(action, from, to, pageable);
        }
        return auditLogRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(from, to, pageable);
    }

    private String getClientIp(HttpServletRequest request) {
        if (request == null) return "unknown";
        String forwarded = request.getHeader("X-Forwarded-For");
        return forwarded != null ? forwarded.split(",")[0].trim() : request.getRemoteAddr();
    }
}
