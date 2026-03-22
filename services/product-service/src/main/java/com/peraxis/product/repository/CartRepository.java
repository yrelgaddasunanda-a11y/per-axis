package com.peraxis.product.repository;

import com.peraxis.product.document.Cart;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface CartRepository extends MongoRepository<Cart, String> {

    Optional<Cart> findByUserId(String userId);

    Optional<Cart> findBySessionId(String sessionId);

    @Query("{ $or: [ { 'userId': ?0 }, { 'sessionId': ?1 } ] }")
    Optional<Cart> findByUserIdOrSessionId(String userId, String sessionId);

    /** Find guest carts inactive since the given time (for abandoned cart Kafka event). */
    @Query("{ 'userId': null, 'lastActivityAt': { $lt: ?0 } }")
    List<Cart> findAbandonedGuestCarts(Instant inactiveSince);

    /** Find active user carts not touched since the given time. */
    @Query("{ 'userId': { $ne: null }, 'lastActivityAt': { $lt: ?0 } }")
    List<Cart> findAbandonedUserCarts(Instant inactiveSince);
}
