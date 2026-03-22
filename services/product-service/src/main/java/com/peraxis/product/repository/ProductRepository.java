package com.peraxis.product.repository;

import com.peraxis.product.document.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends MongoRepository<Product, String> {

    Optional<Product> findBySlug(String slug);

    Page<Product> findByCategoryIdAndStatus(String categoryId, Product.ProductStatus status, Pageable pageable);

    Page<Product> findByStatus(Product.ProductStatus status, Pageable pageable);

    List<Product> findByIsFeaturedTrueAndStatus(Product.ProductStatus status);

    List<Product> findByIsNewArrivalTrueAndStatus(Product.ProductStatus status, Pageable pageable);

    List<Product> findByIsBestSellerTrueAndStatus(Product.ProductStatus status, Pageable pageable);

    List<Product> findByIsOnSaleTrueAndStatus(Product.ProductStatus status, Pageable pageable);

    @Query("{ 'name': { $regex: ?0, $options: 'i' }, 'status': ?1 }")
    Page<Product> searchByNameContaining(String namePattern, Product.ProductStatus status, Pageable pageable);

    @Query("{ 'tags': { $in: ?0 }, 'status': ?1 }")
    Page<Product> findByTagsIn(List<String> tags, Product.ProductStatus status, Pageable pageable);

    @Query("{ 'categoryId': ?0, 'status': ?1, 'basePrice': { $gte: ?2, $lte: ?3 } }")
    Page<Product> findByCategoryAndPriceRange(String categoryId, Product.ProductStatus status,
                                               BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable);

    @Query("{ 'brandId': ?0, 'status': ?1 }")
    Page<Product> findByBrandIdAndStatus(String brandId, Product.ProductStatus status, Pageable pageable);

    @Query("{ 'categoryId': { $in: ?0 }, 'status': 'ACTIVE', '_id': { $ne: ?1 } }")
    List<Product> findRelatedProducts(List<String> categoryIds, String excludeId, Pageable pageable);

    @Query("{ 'averageRating': { $gte: ?0 }, 'status': 'ACTIVE' }")
    Page<Product> findByMinRating(Double minRating, Pageable pageable);

    long countByCategoryId(String categoryId);

    long countByBrandId(String brandId);
}
