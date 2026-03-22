package com.peraxis.product.repository;

import com.peraxis.product.document.UserActivity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.time.Instant;
import java.util.List;

@Repository
public interface UserActivityRepository extends MongoRepository<UserActivity, String> {
    List<UserActivity> findByUserIdAndCreatedAtAfter(String userId, Instant since);
    List<UserActivity> findByProductIdAndEventType(String productId, UserActivity.EventType eventType, Pageable pageable);
    List<UserActivity> findBySessionId(String sessionId);
}
