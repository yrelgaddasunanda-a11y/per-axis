package com.peraxis.user.service;

import com.cloudinary.Cloudinary;
import com.peraxis.user.dto.*;
import com.peraxis.user.entity.User;
import com.peraxis.user.entity.UserAddress;
import com.peraxis.user.exception.ResourceNotFoundException;
import com.peraxis.user.exception.UnauthorizedException;
import com.peraxis.user.repository.UserAddressRepository;
import com.peraxis.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final UserAddressRepository addressRepository;
    private final CloudinaryService cloudinaryService;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private static final String CACHE_USERS = "users";

    // ─── Read ─────────────────────────────────────────────────

    @Cacheable(value = CACHE_USERS, key = "#userId")
    public UserProfileResponse getUserById(String userId) {
        User user = findUserOrThrow(userId);
        return toProfileResponse(user);
    }

    public User findUserOrThrow(String userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
    }

    // ─── Update profile ───────────────────────────────────────

    @Transactional
    @CacheEvict(value = CACHE_USERS, key = "#userId")
    public UserProfileResponse updateProfile(String userId, UpdateProfileRequest request) {
        User user = findUserOrThrow(userId);

        if (request.getName() != null)  user.setName(request.getName());
        if (request.getPhone() != null) user.setPhone(request.getPhone());

        userRepository.save(user);
        publishUserUpdatedEvent(user);
        log.info("Updated profile for userId={}", userId);
        return toProfileResponse(user);
    }

    // ─── Avatar upload ────────────────────────────────────────

    @Transactional
    @CacheEvict(value = CACHE_USERS, key = "#userId")
    public String updateAvatar(String userId, MultipartFile file) throws IOException {
        User user = findUserOrThrow(userId);
        String url = cloudinaryService.uploadAvatar(userId, file);
        user.setAvatarUrl(url);
        userRepository.save(user);
        publishUserUpdatedEvent(user);
        log.info("Avatar updated for userId={} → {}", userId, url);
        return url;
    }

    // ─── Addresses ────────────────────────────────────────────

    public List<AddressResponse> getAddresses(String userId) {
        findUserOrThrow(userId);
        return addressRepository.findByUserIdOrderByIsDefaultDescCreatedAtAsc(userId)
            .stream().map(this::toAddressResponse).collect(Collectors.toList());
    }

    @Transactional
    public AddressResponse addAddress(String userId, AddressRequest request) {
        User user = findUserOrThrow(userId);

        if (request.isDefault()) {
            addressRepository.clearDefaultForUser(userId);
        }

        UserAddress address = UserAddress.builder()
            .user(user)
            .label(request.getLabel())
            .fullName(request.getFullName())
            .phone(request.getPhone())
            .addressLine1(request.getAddressLine1())
            .addressLine2(request.getAddressLine2())
            .city(request.getCity())
            .state(request.getState())
            .postalCode(request.getPostalCode())
            .country(request.getCountry() != null ? request.getCountry() : "IN")
            .isDefault(request.isDefault())
            .build();

        return toAddressResponse(addressRepository.save(address));
    }

    @Transactional
    public AddressResponse updateAddress(String userId, Long addressId, AddressRequest request) {
        UserAddress address = addressRepository.findByIdAndUserId(addressId, userId)
            .orElseThrow(() -> new ResourceNotFoundException("Address not found: " + addressId));

        if (request.isDefault()) {
            addressRepository.clearDefaultForUser(userId);
            address.setDefault(true);
        }

        if (request.getLabel() != null)        address.setLabel(request.getLabel());
        if (request.getFullName() != null)     address.setFullName(request.getFullName());
        if (request.getPhone() != null)        address.setPhone(request.getPhone());
        if (request.getAddressLine1() != null) address.setAddressLine1(request.getAddressLine1());
        if (request.getAddressLine2() != null) address.setAddressLine2(request.getAddressLine2());
        if (request.getCity() != null)         address.setCity(request.getCity());
        if (request.getState() != null)        address.setState(request.getState());
        if (request.getPostalCode() != null)   address.setPostalCode(request.getPostalCode());
        if (request.getCountry() != null)      address.setCountry(request.getCountry());

        return toAddressResponse(addressRepository.save(address));
    }

    @Transactional
    public void deleteAddress(String userId, Long addressId) {
        UserAddress address = addressRepository.findByIdAndUserId(addressId, userId)
            .orElseThrow(() -> new ResourceNotFoundException("Address not found: " + addressId));
        addressRepository.delete(address);
    }

    @Transactional
    public AddressResponse setDefaultAddress(String userId, Long addressId) {
        findUserOrThrow(userId);
        addressRepository.clearDefaultForUser(userId);
        UserAddress address = addressRepository.findByIdAndUserId(addressId, userId)
            .orElseThrow(() -> new ResourceNotFoundException("Address not found: " + addressId));
        address.setDefault(true);
        return toAddressResponse(addressRepository.save(address));
    }

    // ─── Stats & Dashboard ────────────────────────────────────

    public UserStatsResponse getUserStats(String userId) {
        User user = findUserOrThrow(userId);
        return UserStatsResponse.builder()
            .totalOrders(user.getTotalOrders())
            .totalSpent(user.getTotalSpent())
            .loyaltyPoints(user.getLoyaltyPoints())
            .memberSince(user.getCreatedAt())
            .build();
    }

    public UserDashboardResponse getUserDashboard(String userId) {
        UserProfileResponse profile = getUserById(userId);
        UserStatsResponse stats     = getUserStats(userId);

        // NOTE: wishlistCount and recentOrders would be fetched via gRPC from product/order services.
        // Here we return a lightweight stub; extend with actual gRPC calls as needed.
        return UserDashboardResponse.builder()
            .profile(profile)
            .stats(stats)
            .wishlistCount(0)
            .unreadNotifications(0)
            .recentOrders(List.of())
            .build();
    }

    // ─── Helpers ─────────────────────────────────────────────

    private void publishUserUpdatedEvent(User user) {
        try {
            kafkaTemplate.send("user.updated", user.getId(),
                Map.of(
                    "userId",    user.getId(),
                    "name",      user.getName(),
                    "avatarUrl", user.getAvatarUrl() != null ? user.getAvatarUrl() : "",
                    "phone",     user.getPhone()     != null ? user.getPhone()     : ""
                ));
        } catch (Exception ex) {
            log.warn("Failed to publish user.updated for userId={}: {}", user.getId(), ex.getMessage());
        }
    }

    public UserProfileResponse toProfileResponse(User user) {
        return UserProfileResponse.builder()
            .id(user.getId())
            .email(user.getEmail())
            .name(user.getName())
            .phone(user.getPhone())
            .avatarUrl(user.getAvatarUrl())
            .emailVerified(user.isEmailVerified())
            .loyaltyPoints(user.getLoyaltyPoints())
            .memberSince(user.getCreatedAt())
            .build();
    }

    private AddressResponse toAddressResponse(UserAddress a) {
        return AddressResponse.builder()
            .id(a.getId())
            .label(a.getLabel())
            .fullName(a.getFullName())
            .phone(a.getPhone())
            .addressLine1(a.getAddressLine1())
            .addressLine2(a.getAddressLine2())
            .city(a.getCity())
            .state(a.getState())
            .postalCode(a.getPostalCode())
            .country(a.getCountry())
            .isDefault(a.isDefault())
            .build();
    }
}
