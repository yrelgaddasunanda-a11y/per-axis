package com.peraxis.admin.controller;

import com.peraxis.admin.document.AuditLog;
import com.peraxis.admin.document.SystemSetting;
import com.peraxis.admin.repository.AuditLogRepository;
import com.peraxis.admin.repository.SystemSettingRepository;
import com.peraxis.admin.service.AuditLogService;
import com.peraxis.admin.service.SystemHealthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/system")
@RequiredArgsConstructor
@Tag(name = "System", description = "Health checks, audit trail, settings management")
public class SystemController {

    private final SystemHealthService    healthService;
    private final AuditLogService        auditLogService;
    private final AuditLogRepository     auditLogRepository;
    private final SystemSettingRepository settingRepository;

    @GetMapping("/health")
    @Operation(summary = "Ping all microservices and return unified health status")
    public ResponseEntity<Map<String, Object>> getHealth() {
        return ResponseEntity.ok(healthService.getAllServiceHealth());
    }

    @GetMapping("/audit-trail")
    @Operation(summary = "Get filtered audit trail (admin actions log)")
    public ResponseEntity<Page<AuditLog>> getAuditTrail(
        @RequestParam(required = false) String action,
        @RequestParam(required = false) String from,
        @RequestParam(required = false) String to,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "50") int size
    ) {
        Instant fromInst = from != null ? Instant.parse(from)
            : LocalDate.now(ZoneOffset.UTC).minusDays(7).atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant toInst   = to   != null ? Instant.parse(to) : Instant.now();
        return ResponseEntity.ok(auditLogService.getAuditTrail(action, fromInst, toInst, page, size));
    }

    @GetMapping("/settings")
    @Operation(summary = "Get all system settings")
    public ResponseEntity<List<SystemSetting>> getSettings() {
        return ResponseEntity.ok(settingRepository.findAll());
    }

    @PostMapping("/settings")
    @Operation(summary = "Create or update a system setting")
    public ResponseEntity<SystemSetting> upsertSetting(
        @RequestBody SystemSetting setting,
        @AuthenticationPrincipal UserDetails principal,
        HttpServletRequest request) {
        SystemSetting existing = settingRepository.findBySettingKey(setting.getSettingKey())
            .orElse(setting);
        existing.setSettingValue(setting.getSettingValue());
        existing.setDescription(setting.getDescription());
        existing.setCategory(setting.getCategory());
        existing.setPublic(setting.isPublic());
        existing.setUpdatedBy(principal.getUsername());
        SystemSetting saved = settingRepository.save(existing);
        auditLogService.log(principal.getUsername(), "", "UPDATE_SETTING", "SETTING",
            setting.getSettingKey(), "value: " + setting.getSettingValue(),
            Map.of("key", setting.getSettingKey(), "value", setting.getSettingValue()), request);
        return ResponseEntity.ok(saved);
    }
}
