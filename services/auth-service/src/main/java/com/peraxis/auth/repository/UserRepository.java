package com.peraxis.auth.repository;

import com.peraxis.auth.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    Optional<User> findByGoogleId(String googleId);

    Optional<User> findByEmailVerificationToken(String token);

    Optional<User> findByPasswordResetToken(String token);

    boolean existsByEmail(String email);

    @Modifying
    @Query("UPDATE User u SET u.lastLoginAt = :now WHERE u.id = :id")
    void updateLastLoginAt(UUID id, Instant now);

    @Modifying
    @Query("UPDATE User u SET u.emailVerified = true, " +
           "u.emailVerificationToken = null, u.emailVerificationExpiresAt = null " +
           "WHERE u.id = :id")
    void markEmailVerified(UUID id);

    @Modifying
    @Query("UPDATE User u SET u.passwordHash = :hash, " +
           "u.passwordResetToken = null, u.passwordResetExpiresAt = null " +
           "WHERE u.id = :id")
    void updatePassword(UUID id, String hash);
}
