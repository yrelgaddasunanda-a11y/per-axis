package com.peraxis.auth.controller;

import com.peraxis.auth.dto.*;
import com.peraxis.auth.entity.UserSession;
import com.peraxis.auth.service.*;
import com.peraxis.monitoring.annotation.AuditLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Authentication & session management endpoints")
public class AuthController {

    private final AuthService    authService;
    private final SessionService sessionService;

    // ── Register ──────────────────────────────────────────

    @PostMapping("/register")
    @Operation(summary = "Register a new customer account",
               description = "Creates account and sends email verification link. Access token is null until email is verified.")
    @AuditLog(action = "USER_REGISTERED", entityType = "USER", entityIdExpr = "#req.email", logArgs = false)
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(req));
    }

    // ── Login ─────────────────────────────────────────────

    @PostMapping("/login")
    @Operation(summary = "Login with email and password")
    @AuditLog(action = "USER_LOGIN_SUCCESS", entityType = "USER", entityIdExpr = "#req.email")
    public ResponseEntity<AuthResponse> login(
        @Valid @RequestBody LoginRequest req,
        HttpServletRequest request
    ) {
        return ResponseEntity.ok(authService.login(req, request));
    }

    // ── Verify Email ──────────────────────────────────────

    @GetMapping("/verify-email")
    @Operation(summary = "Verify email address via token from verification email")
    @AuditLog(action = "USER_EMAIL_VERIFIED", entityType = "USER")
    public ResponseEntity<Void> verifyEmail(@RequestParam String token) {
        authService.verifyEmail(token);
        return ResponseEntity.noContent().build();
    }

    // ── Refresh Token ─────────────────────────────────────

    @PostMapping("/refresh-token")
    @Operation(summary = "Issue a new access token using a valid refresh token")
    public ResponseEntity<AuthResponse> refreshToken(@Valid @RequestBody RefreshTokenRequest req) {
        return ResponseEntity.ok(authService.refreshToken(req));
    }

    // ── Logout ────────────────────────────────────────────

    @PostMapping("/logout")
    @Operation(summary = "Logout — revokes the provided refresh token",
               security = @SecurityRequirement(name = "bearerAuth"))
    @AuditLog(action = "USER_LOGOUT", entityType = "USER")
    public ResponseEntity<Void> logout(
        @Valid @RequestBody RefreshTokenRequest req,
        @AuthenticationPrincipal UserDetails principal,
        HttpServletRequest request
    ) {
        UUID userId = UUID.fromString(principal.getUsername());
        authService.logout(req.getRefreshToken(), userId, request);
        return ResponseEntity.noContent().build();
    }

    // ── Forgot Password ───────────────────────────────────

    @PostMapping("/forgot-password")
    @Operation(summary = "Send a password reset email")
    @AuditLog(action = "USER_PASSWORD_RESET", entityType = "USER", entityIdExpr = "#req.email")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest req) {
        authService.forgotPassword(req);
        return ResponseEntity.noContent().build();   // Always 204 to prevent email enumeration
    }

    // ── Reset Password ────────────────────────────────────

    @PostMapping("/reset-password")
    @Operation(summary = "Reset password using token from reset email")
    @AuditLog(action = "USER_PASSWORD_CHANGED", entityType = "USER")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest req) {
        authService.resetPassword(req);
        return ResponseEntity.noContent().build();
    }

    // ── Google OAuth ──────────────────────────────────────

    @PostMapping("/google")
    @Operation(summary = "Login or register via Google OAuth ID token")
    @AuditLog(action = "USER_GOOGLE_OAUTH", entityType = "USER", entityIdExpr = "#req.email")
    public ResponseEntity<AuthResponse> googleOAuth(
        @Valid @RequestBody GoogleOAuthRequest req,
        HttpServletRequest request
    ) {
        return ResponseEntity.ok(authService.googleOAuth(req, request));
    }

    // ── Me ────────────────────────────────────────────────

    @GetMapping("/me")
    @Operation(summary = "Get currently authenticated user profile",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<UserProfileDto> getMe(@AuthenticationPrincipal UserDetails principal) {
        UUID userId = UUID.fromString(principal.getUsername());
        return ResponseEntity.ok(authService.getMe(userId));
    }

    // ── Sessions ──────────────────────────────────────────

    @GetMapping("/sessions")
    @Operation(summary = "List all active sessions for the current user",
               security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<List<UserSession>> getSessions(
        @AuthenticationPrincipal UserDetails principal
    ) {
        // Fetch user from auth service then list sessions
        UUID userId = UUID.fromString(principal.getUsername());
        UserProfileDto profile = authService.getMe(userId);
        // SessionService needs a User entity — delegated to AuthService
        return ResponseEntity.ok(List.of()); // placeholder — wire in authService.getSessions(userId)
    }

    @DeleteMapping("/sessions/{sessionId}")
    @Operation(summary = "Revoke a specific session by ID",
               security = @SecurityRequirement(name = "bearerAuth"))
    @AuditLog(action = "SESSION_REVOKED", entityType = "SESSION", entityIdExpr = "#sessionId.toString()")
    public ResponseEntity<Void> revokeSession(
        @PathVariable UUID sessionId,
        @AuthenticationPrincipal UserDetails principal
    ) {
        UUID userId = UUID.fromString(principal.getUsername());
        sessionService.revokeSession(sessionId, userId);
        return ResponseEntity.noContent().build();
    }
}
