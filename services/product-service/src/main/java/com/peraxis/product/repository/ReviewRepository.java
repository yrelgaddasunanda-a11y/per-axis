package com.peraxis.product.repository;

import com.peraxis.product.document.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ReviewRepository extends MongoRepository<Review, String> {
    Page<Review> findByProductIdAndIsApprovedTrue(String productId, Pageable pageable);
    Page<Review> findByProductId(String productId, Pageable pageable);
    Optional<Review> findByProductIdAndUserId(String productId, String userId);
    boolean existsByProductIdAndUserId(String productId, String userId);

    @Query(value = "{ 'productId': ?0, 'isApproved': true }",
           count = true)
    long countApprovedByProductId(String productId);

    @Query("{ 'productId': ?0, 'isApproved': true }")
    Page<Review> findApprovedByProductId(String productId, Pageable pageable);

    @Query(value = "{ 'productId': ?0, 'isApproved': true }",
           fields = "{ 'rating': 1 }")
    java.util.List<Review> findRatingsByProductId(String productId);
}
