package com.peraxis.inventory.repository;

import com.peraxis.inventory.document.StockReservation;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface StockReservationRepository extends MongoRepository<StockReservation, String> {

    Optional<StockReservation> findByOrderId(String orderId);

    List<StockReservation> findByStatusAndExpiresAtBefore(
        StockReservation.ReservationStatus status, Instant expiresAt);
}
