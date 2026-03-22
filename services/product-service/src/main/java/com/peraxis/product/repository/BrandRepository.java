package com.peraxis.product.repository;

import com.peraxis.product.document.Brand;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BrandRepository extends MongoRepository<Brand, String> {
    Optional<Brand> findBySlug(String slug);
    List<Brand> findByIsActiveTrueOrderByNameAsc();
    List<Brand> findByIsFeaturedTrueAndIsActiveTrue();
}
