package com.peraxis.product.service;

import com.peraxis.product.document.Review;
import com.peraxis.product.dto.request.AddReviewRequest;
import com.peraxis.product.exception.ProductNotFoundException;
import com.peraxis.product.kafka.ProductEventProducer;
import com.peraxis.product.repository.ProductRepository;
import com.peraxis.product.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository   reviewRepository;
    private final ProductRepository  productRepository;
    private final ProductEventProducer eventProducer;

    // ── Add Review ───────────────────────────────────────

    public Review addReview(String productId, String userId, AddReviewRequest req) {
        if (!productRepository.existsById(productId)) {
            throw new ProductNotFoundException("Product not found: " + productId);
        }
        if (reviewRepository.existsByProductIdAndUserId(productId, userId)) {
            throw new IllegalStateException("You have already reviewed this product");
        }

        Review review = Review.builder()
            .productId(productId)
            .userId(userId)
            .rating(req.getRating())
            .title(req.getTitle())
            .comment(req.getComment())
            .isApproved(false)  // requires admin approval by default
            .helpfulCount(0)
            .build();

        review = reviewRepository.save(review);
        updateProductRating(productId);
        return review;
    }

    // ── Approve (Admin) ──────────────────────────────────

    public Review approveReview(String reviewId) {
        Review review = findById(reviewId);
        review.setApproved(true);
        return reviewRepository.save(review);
    }

    // ── Delete ────────────────────────────────────────────

    public void deleteReview(String reviewId, String requestingUserId, boolean isAdmin) {
        Review review = findById(reviewId);
        if (!isAdmin && !review.getUserId().equals(requestingUserId)) {
            throw new AccessDeniedException("Cannot delete another user's review");
        }
        reviewRepository.deleteById(reviewId);
        updateProductRating(review.getProductId());
    }

    // ── Admin Reply ───────────────────────────────────────

    public Review addAdminReply(String reviewId, String reply) {
        Review review = findById(reviewId);
        review.setAdminReply(reply);
        review.setAdminReplyAt(Instant.now());
        return reviewRepository.save(review);
    }

    // ── Helpful ───────────────────────────────────────────

    public Review markHelpful(String reviewId, String userId) {
        Review review = findById(reviewId);
        if (!review.getHelpfulMarkedBy().contains(userId)) {
            review.getHelpfulMarkedBy().add(userId);
            review.setHelpfulCount(review.getHelpfulCount() + 1);
        }
        return reviewRepository.save(review);
    }

    // ── List ──────────────────────────────────────────────

    public Page<Review> getApprovedReviews(String productId, int page, int size, String sortBy) {
        Sort sort = Sort.by(Sort.Direction.DESC, sortBy.equals("helpful") ? "helpfulCount" : "createdAt");
        return reviewRepository.findByProductIdAndIsApprovedTrue(productId, PageRequest.of(page, size, sort));
    }

    // ── Helpers ───────────────────────────────────────────

    private Review findById(String id) {
        return reviewRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Review not found: " + id));
    }

    /** Recalculate and persist average rating on product after add/delete. */
    private void updateProductRating(String productId) {
        List<Review> ratings = reviewRepository.findRatingsByProductId(productId);
        if (ratings.isEmpty()) return;

        double avg = ratings.stream().mapToInt(Review::getRating).average().orElse(0.0);
        long count = reviewRepository.countApprovedByProductId(productId);

        productRepository.findById(productId).ifPresent(p -> {
            p.setAverageRating(Math.round(avg * 10.0) / 10.0);
            p.setReviewCount((int) count);
            productRepository.save(p);
        });
    }
}
