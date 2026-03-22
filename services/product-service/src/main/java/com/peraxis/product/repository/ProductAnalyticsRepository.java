package com.peraxis.product.repository;

import com.peraxis.product.document.ProductAnalytics;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductAnalyticsRepository extends MongoRepository<ProductAnalytics, String> {
    Optional<ProductAnalytics> findByProductIdAndDate(String productId, LocalDate date);
    List<ProductAnalytics> findByProductIdAndDateBetween(String productId, LocalDate from, LocalDate to);
    List<ProductAnalytics> findByDateBetweenOrderByRevenueDesc(LocalDate from, LocalDate to);

    @Query(value = "{ 'date': { $gte: ?0, $lte: ?1 } }",
           sort  = "{ 'views': -1 }")
    List<ProductAnalytics> findTopViewedByDateRange(LocalDate from, LocalDate to, org.springframework.data.domain.Pageable pageable);
}
