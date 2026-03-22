package com.peraxis.auth.repository;

import com.peraxis.auth.entity.User;
import com.peraxis.auth.entity.UserSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserSessionRepository extends JpaRepository<UserSession, UUID> {

    Optional<UserSession> findBySessionToken(String sessionToken);

    List<UserSession> findAllByUserAndIsActiveTrue(User user);

    @Modifying
    @Query("UPDATE UserSession s SET s.isActive = false WHERE s.user = :user")
    void deactivateAllByUser(User user);

    @Modifying
    @Query("UPDATE UserSession s SET s.isActive = false WHERE s.id = :id AND s.user.id = :userId")
    int deactivateByIdAndUserId(UUID id, UUID userId);
}
