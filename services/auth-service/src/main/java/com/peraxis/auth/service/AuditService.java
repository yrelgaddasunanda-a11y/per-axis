package com.peraxis.auth.service;

import com.peraxis.auth.entity.AuditLog;
import com.peraxis.auth.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Async
    public void log(UUID userId, String action, String entityType, String entityId,
                    String ipAddress, String userAgent) {
        AuditLog entry = AuditLog.builder()
            .userId(userId != null ? userId.toString() : null)
            .action(action)
            .entityType(entityType)
            .entityId(entityId)
            .ipAddress(ipAddress)
            .userAgent(userAgent)
            .build();
        auditLogRepository.save(entry);
    }

    @Async
    public void log(UUID userId, String action, String entityType, String entityId,
                    HttpServletRequest request) {
        String ip = extractIp(request);
        String ua = request.getHeader("User-Agent");
        log(userId, action, entityType, entityId, ip, ua);
    }

    private String extractIp(HttpServletRequest req) {
        String xff = req.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) return xff.split(",")[0].trim();
        String xri = req.getHeader("X-Real-IP");
        return xri != null ? xri : req.getRemoteAddr();
    }
}
