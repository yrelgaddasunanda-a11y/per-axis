package com.peraxis.notification.controller;

import com.peraxis.notification.service.AdminBroadcastService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/notifications")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin - Notifications", description = "Admin notification management")
@SecurityRequirement(name = "bearerAuth")
public class AdminNotificationController {

    private final AdminBroadcastService broadcastService;

    @PostMapping("/broadcast")
    @Operation(summary = "Send broadcast email to a list of recipients")
    public ResponseEntity<Map<String, Object>> broadcast(
        @Valid @RequestBody BroadcastRequest req
    ) {
        broadcastService.sendBroadcast(req.getRecipients(), req.getSubject(), req.getHtmlBody());
        return ResponseEntity.accepted().body(Map.of(
            "status",     "queued",
            "recipients", req.getRecipients().size(),
            "subject",    req.getSubject()
        ));
    }

    @Data
    public static class BroadcastRequest {
        @NotEmpty
        private List<String> recipients;
        @NotBlank
        private String subject;
        @NotBlank
        private String htmlBody;
    }
}
