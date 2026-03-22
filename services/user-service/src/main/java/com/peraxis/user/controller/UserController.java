package com.peraxis.user.controller;

import com.peraxis.user.dto.*;
import com.peraxis.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "User Profile", description = "Manage user profiles and addresses")
public class UserController {

    private final UserService userService;

    // ── Profile ────────────────────────────────────────────────

    @GetMapping("/me")
    @Operation(summary = "Get own profile")
    public ResponseEntity<UserProfileResponse> getMyProfile(
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(userService.getUserById(userId));
    }

    @PutMapping("/me")
    @Operation(summary = "Update own profile (name, phone)")
    public ResponseEntity<UserProfileResponse> updateMyProfile(
            @AuthenticationPrincipal String userId,
            @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(userService.updateProfile(userId, request));
    }

    @PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload avatar image")
    public ResponseEntity<Map<String, String>> uploadAvatar(
            @AuthenticationPrincipal String userId,
            @RequestPart("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "File is empty"));
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return ResponseEntity.badRequest().body(Map.of("error", "File must be an image"));
        }
        String avatarUrl = userService.updateAvatar(userId, file);
        return ResponseEntity.ok(Map.of("avatarUrl", avatarUrl));
    }

    // ── Addresses ─────────────────────────────────────────────

    @GetMapping("/me/addresses")
    @Operation(summary = "Get all shipping addresses")
    public ResponseEntity<List<AddressResponse>> getAddresses(
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(userService.getAddresses(userId));
    }

    @PostMapping("/me/addresses")
    @Operation(summary = "Add a new shipping address")
    public ResponseEntity<AddressResponse> addAddress(
            @AuthenticationPrincipal String userId,
            @Valid @RequestBody AddressRequest request) {
        return ResponseEntity.ok(userService.addAddress(userId, request));
    }

    @PutMapping("/me/addresses/{addressId}")
    @Operation(summary = "Update a shipping address")
    public ResponseEntity<AddressResponse> updateAddress(
            @AuthenticationPrincipal String userId,
            @PathVariable Long addressId,
            @Valid @RequestBody AddressRequest request) {
        return ResponseEntity.ok(userService.updateAddress(userId, addressId, request));
    }

    @DeleteMapping("/me/addresses/{addressId}")
    @Operation(summary = "Delete a shipping address")
    public ResponseEntity<Void> deleteAddress(
            @AuthenticationPrincipal String userId,
            @PathVariable Long addressId) {
        userService.deleteAddress(userId, addressId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/me/addresses/{addressId}/default")
    @Operation(summary = "Set address as default")
    public ResponseEntity<AddressResponse> setDefaultAddress(
            @AuthenticationPrincipal String userId,
            @PathVariable Long addressId) {
        return ResponseEntity.ok(userService.setDefaultAddress(userId, addressId));
    }

    // ── Stats & Dashboard ─────────────────────────────────────

    @GetMapping("/me/stats")
    @Operation(summary = "Get user stats (orders, spending, loyalty points)")
    public ResponseEntity<UserStatsResponse> getMyStats(
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(userService.getUserStats(userId));
    }

    @GetMapping("/me/dashboard")
    @Operation(summary = "Get full dashboard view")
    public ResponseEntity<UserDashboardResponse> getMyDashboard(
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(userService.getUserDashboard(userId));
    }
}
