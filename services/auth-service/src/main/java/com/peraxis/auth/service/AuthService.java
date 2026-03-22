package com.peraxis.auth.service;

import com.peraxis.auth.dto.*;
import com.peraxis.auth.entity.RefreshToken;
import com.peraxis.auth.entity.User;
import com.peraxis.auth.exception.*;
import com.peraxis.auth.kafka.AuthEventProducer;
import com.peraxis.auth.repository.UserRepository;
import com.peraxis.auth.security.JwtTokenProvider;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collections;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository    userRepository;
    private final JwtTokenProvider  jwtTokenProvider;
    private final PasswordEncoder   passwordEncoder;
    private final TokenService      tokenService;
    private final EmailService      emailService;
    private final SessionService    sessionService;
    private final AuditService      auditService;
    private final AuthEventProducer eventProducer;

    @Value("${app.email-verification-expiry-hours:24}")
    private int emailVerificationExpiryHours;

    @Value("${app.password-reset-expiry-hours:1}")
    private int passwordResetExpiryHours;

    @Value("${spring.security.oauth2.client.registration.google.client-id}")
    private String googleClientId;

    // ── Register ──────────────────────────────────────────

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (userRepository.existsByEmail(req.getEmail().toLowerCase())) {
            throw new UserAlreadyExistsException("Email already in use: " + req.getEmail());
        }

        String verificationToken = UUID.randomUUID().toString();
        User user = User.builder()
            .email(req.getEmail().toLowerCase())
            .passwordHash(passwordEncoder.encode(req.getPassword()))
            .firstName(req.getFirstName())
            .lastName(req.getLastName())
            .role(User.Role.CUSTOMER)
            .emailVerificationToken(verificationToken)
            .emailVerificationExpiresAt(Instant.now().plusSeconds(emailVerificationExpiryHours * 3600L))
            .build();

        userRepository.save(user);
        eventProducer.publishUserRegistered(user.getId(), user.getEmail(), user.getFirstName(), verificationToken);

        return buildAuthResponse(user, null);  // no tokens until email verified
    }

    // ── Login ─────────────────────────────────────────────

    @Transactional
    public AuthResponse login(LoginRequest req, HttpServletRequest request) {
        User user = userRepository.findByEmail(req.getEmail().toLowerCase())
            .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new InvalidCredentialsException("Invalid email or password");
        }
        if (!user.isEmailVerified()) {
            throw new EmailNotVerifiedException("Please verify your email before logging in");
        }
        if (user.isBanned()) {
            throw new UserBannedException("Account is suspended: " + user.getBanReason());
        }

        userRepository.updateLastLoginAt(user.getId(), Instant.now());

        String rawToken   = TokenService.generateRawToken();
        String accessJwt  = jwtTokenProvider.generateAccessToken(user.getId(), user.getEmail(), user.getRole().name());
        tokenService.createRefreshToken(user, rawToken, request.getHeader("User-Agent"), getIp(request));

        sessionService.createSession(user, request, rawToken);
        auditService.log(user.getId(), "USER_LOGIN", "USER", user.getId().toString(), request);
        eventProducer.publishUserLogin(user.getId(), user.getEmail(), request.getHeader("User-Agent"), getIp(request));

        return buildAuthResponse(user, rawToken, accessJwt);
    }

    // ── Verify Email ──────────────────────────────────────

    @Transactional
    public void verifyEmail(String token) {
        User user = userRepository.findByEmailVerificationToken(token)
            .orElseThrow(() -> new InvalidTokenException("Invalid or expired verification token"));

        if (Instant.now().isAfter(user.getEmailVerificationExpiresAt())) {
            throw new InvalidTokenException("Verification link has expired. Please request a new one.");
        }

        userRepository.markEmailVerified(user.getId());
        eventProducer.publishUserVerified(user.getId(), user.getEmail(), user.getFirstName());
    }

    // ── Refresh Token ─────────────────────────────────────

    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest req) {
        RefreshToken stored = tokenService.validateRefreshToken(req.getRefreshToken());
        User user = stored.getUser();

        tokenService.revokeToken(req.getRefreshToken());

        String newRawToken  = TokenService.generateRawToken();
        String newAccessJwt = jwtTokenProvider.generateAccessToken(user.getId(), user.getEmail(), user.getRole().name());
        tokenService.createRefreshToken(user, newRawToken, stored.getDeviceInfo(), stored.getIpAddress());

        return buildAuthResponse(user, newRawToken, newAccessJwt);
    }

    // ── Logout ────────────────────────────────────────────

    @Transactional
    public void logout(String rawRefreshToken, UUID userId, HttpServletRequest request) {
        tokenService.revokeToken(rawRefreshToken);
        auditService.log(userId, "USER_LOGOUT", "USER", userId.toString(), request);
    }

    // ── Forgot Password ───────────────────────────────────

    @Transactional
    public void forgotPassword(ForgotPasswordRequest req) {
        userRepository.findByEmail(req.getEmail().toLowerCase()).ifPresent(user -> {
            String resetToken = UUID.randomUUID().toString();
            user.setPasswordResetToken(resetToken);
            user.setPasswordResetExpiresAt(Instant.now().plusSeconds(passwordResetExpiryHours * 3600L));
            userRepository.save(user);
            emailService.sendPasswordResetEmail(user, resetToken);
            eventProducer.publishPasswordReset(user.getId(), user.getEmail());
        });
        // Always return success to prevent email enumeration
    }

    // ── Reset Password ────────────────────────────────────

    @Transactional
    public void resetPassword(ResetPasswordRequest req) {
        if (!req.getNewPassword().equals(req.getConfirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match");
        }

        User user = userRepository.findByPasswordResetToken(req.getToken())
            .orElseThrow(() -> new InvalidTokenException("Invalid or expired reset token"));

        if (Instant.now().isAfter(user.getPasswordResetExpiresAt())) {
            throw new InvalidTokenException("Password reset link has expired");
        }

        userRepository.updatePassword(user.getId(), passwordEncoder.encode(req.getNewPassword()));
        tokenService.revokeAllUserTokens(user);
        sessionService.revokeAllSessions(user);
        eventProducer.publishPasswordReset(user.getId(), user.getEmail());
    }

    // ── Google OAuth ──────────────────────────────────────

    @Transactional
    public AuthResponse googleOAuth(GoogleOAuthRequest req, HttpServletRequest request) {
        GoogleIdToken.Payload payload = verifyGoogleToken(req.getGoogleToken());

        String googleId = payload.getSubject();
        String email    = payload.getEmail();
        String firstName = (String) payload.get("given_name");
        String lastName  = (String) payload.get("family_name");
        String avatar    = (String) payload.get("picture");

        User user = userRepository.findByGoogleId(googleId)
            .or(() -> userRepository.findByEmail(email.toLowerCase()))
            .map(existing -> {
                if (existing.getGoogleId() == null) {
                    existing.setGoogleId(googleId);
                    existing.setEmailVerified(true);
                    userRepository.save(existing);
                }
                return existing;
            })
            .orElseGet(() -> {
                User newUser = User.builder()
                    .email(email.toLowerCase())
                    .googleId(googleId)
                    .firstName(firstName != null ? firstName : "")
                    .lastName(lastName   != null ? lastName  : "")
                    .avatarUrl(avatar)
                    .role(User.Role.CUSTOMER)
                    .emailVerified(true)
                    .build();
                User saved = userRepository.save(newUser);
                eventProducer.publishUserVerified(saved.getId(), saved.getEmail(), saved.getFirstName());
                return saved;
            });

        if (user.isBanned()) {
            throw new UserBannedException("Account is suspended: " + user.getBanReason());
        }

        userRepository.updateLastLoginAt(user.getId(), Instant.now());
        String rawToken  = TokenService.generateRawToken();
        String accessJwt = jwtTokenProvider.generateAccessToken(user.getId(), user.getEmail(), user.getRole().name());
        tokenService.createRefreshToken(user, rawToken, request.getHeader("User-Agent"), getIp(request));
        sessionService.createSession(user, request, rawToken);
        auditService.log(user.getId(), "GOOGLE_LOGIN", "USER", user.getId().toString(), request);

        return buildAuthResponse(user, rawToken, accessJwt);
    }

    // ── Get current user ──────────────────────────────────

    @Transactional(readOnly = true)
    public UserProfileDto getMe(UUID userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found"));
        return toProfile(user);
    }

    // ── Helpers ───────────────────────────────────────────

    private AuthResponse buildAuthResponse(User user, String rawRefreshToken) {
        return buildAuthResponse(user, rawRefreshToken, null);
    }

    private AuthResponse buildAuthResponse(User user, String rawRefreshToken, String accessToken) {
        return AuthResponse.builder()
            .accessToken(accessToken)
            .refreshToken(rawRefreshToken)
            .tokenType("Bearer")
            .expiresIn(jwtTokenProvider.getAccessTokenExpiryMs() / 1000)
            .user(toProfile(user))
            .build();
    }

    private UserProfileDto toProfile(User user) {
        return UserProfileDto.builder()
            .id(user.getId())
            .email(user.getEmail())
            .firstName(user.getFirstName())
            .lastName(user.getLastName())
            .phone(user.getPhone())
            .role(user.getRole().name())
            .emailVerified(user.isEmailVerified())
            .avatarUrl(user.getAvatarUrl())
            .lastLoginAt(user.getLastLoginAt())
            .createdAt(user.getCreatedAt())
            .build();
    }

    private GoogleIdToken.Payload verifyGoogleToken(String idToken) {
        try {
            GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(
                new NetHttpTransport(), new GsonFactory())
                .setAudience(Collections.singletonList(googleClientId))
                .build();
            GoogleIdToken gToken = verifier.verify(idToken);
            if (gToken == null) throw new InvalidTokenException("Invalid Google token");
            return gToken.getPayload();
        } catch (Exception e) {
            throw new InvalidTokenException("Failed to verify Google token: " + e.getMessage());
        }
    }

    private String getIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) return xff.split(",")[0].trim();
        return request.getRemoteAddr();
    }
}
