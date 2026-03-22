package com.peraxis.auth.service;

import com.peraxis.auth.entity.RefreshToken;
import com.peraxis.auth.entity.User;
import com.peraxis.auth.exception.InvalidTokenException;
import com.peraxis.auth.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenService {

    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${jwt.refresh-token-expiry-ms}")
    private long refreshTokenExpiryMs;

    // ── Create ────────────────────────────────────────────

    @Transactional
    public RefreshToken createRefreshToken(User user, String rawToken, String deviceInfo, String ipAddress) {
        RefreshToken token = RefreshToken.builder()
            .user(user)
            .token(hash(rawToken))   // store hashed — never raw
            .deviceInfo(deviceInfo)
            .ipAddress(ipAddress)
            .expiresAt(Instant.now().plusMillis(refreshTokenExpiryMs))
            .build();
        return refreshTokenRepository.save(token);
    }

    // ── Validate ──────────────────────────────────────────

    @Transactional(readOnly = true)
    public RefreshToken validateRefreshToken(String rawToken) {
        String hashed = hash(rawToken);
        RefreshToken token = refreshTokenRepository.findByToken(hashed)
            .orElseThrow(() -> new InvalidTokenException("Refresh token not found"));

        if (!token.isValid()) {
            throw new InvalidTokenException("Refresh token is expired or revoked");
        }
        return token;
    }

    // ── Revoke ────────────────────────────────────────────

    @Transactional
    public void revokeToken(String rawToken) {
        refreshTokenRepository.findByToken(hash(rawToken)).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
        });
    }

    @Transactional
    public void revokeAllUserTokens(User user) {
        refreshTokenRepository.revokeAllByUser(user);
    }

    // ── Cleanup (runs nightly) ────────────────────────────

    @Scheduled(cron = "0 0 2 * * *")   // 2 AM every day
    @Transactional
    public void purgeExpiredTokens() {
        int deleted = refreshTokenRepository.deleteAllExpired(Instant.now());
        log.info("Purged {} expired refresh tokens", deleted);
    }

    // ── Helpers ───────────────────────────────────────────

    public static String hash(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encoded = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encoded);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    public static String generateRawToken() {
        return UUID.randomUUID().toString() + UUID.randomUUID().toString();
    }
}
