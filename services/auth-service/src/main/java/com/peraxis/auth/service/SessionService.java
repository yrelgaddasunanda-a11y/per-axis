package com.peraxis.auth.service;

import com.peraxis.auth.entity.User;
import com.peraxis.auth.entity.UserSession;
import com.peraxis.auth.repository.UserSessionRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SessionService {

    private final UserSessionRepository sessionRepository;

    @Transactional
    public UserSession createSession(User user, HttpServletRequest request, String sessionToken) {
        String userAgent = request.getHeader("User-Agent");
        UserAgentInfo info = parseUserAgent(userAgent);

        UserSession session = UserSession.builder()
            .user(user)
            .sessionToken(sessionToken)
            .deviceType(info.deviceType())
            .deviceName(info.deviceName())
            .browser(info.browser())
            .os(info.os())
            .ipAddress(getClientIp(request))
            .isActive(true)
            .lastActiveAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(7 * 24 * 3600))  // 7 days
            .build();

        return sessionRepository.save(session);
    }

    @Transactional(readOnly = true)
    public List<UserSession> getActiveSessions(User user) {
        return sessionRepository.findAllByUserAndIsActiveTrue(user);
    }

    @Transactional
    public boolean revokeSession(UUID sessionId, UUID userId) {
        return sessionRepository.deactivateByIdAndUserId(sessionId, userId) > 0;
    }

    @Transactional
    public void revokeAllSessions(User user) {
        sessionRepository.deactivateAllByUser(user);
    }

    /** Extract real IP considering reverse proxy headers. */
    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        String xRealIp = request.getHeader("X-Real-IP");
        return xRealIp != null ? xRealIp : request.getRemoteAddr();
    }

    /** Minimal user-agent parsing — replace with ua-parser-java in production. */
    private UserAgentInfo parseUserAgent(String ua) {
        if (ua == null) return new UserAgentInfo("DESKTOP", "Unknown", "Unknown", "Unknown");
        String deviceType = ua.contains("Mobile") ? "MOBILE" : ua.contains("Tablet") ? "TABLET" : "DESKTOP";
        String browser = ua.contains("Chrome") ? "Chrome"
            : ua.contains("Firefox") ? "Firefox"
            : ua.contains("Safari") ? "Safari"
            : "Unknown";
        String os = ua.contains("Windows") ? "Windows"
            : ua.contains("Mac OS") ? "macOS"
            : ua.contains("Linux") ? "Linux"
            : ua.contains("Android") ? "Android"
            : ua.contains("iPhone") || ua.contains("iPad") ? "iOS"
            : "Unknown";
        return new UserAgentInfo(deviceType, deviceType + " (" + os + ")", browser, os);
    }

    private record UserAgentInfo(String deviceType, String deviceName, String browser, String os) {}
}
