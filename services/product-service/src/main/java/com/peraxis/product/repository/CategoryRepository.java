package com.peraxis.product.repository;

import com.peraxis.product.document.Category;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends MongoRepository<Category, String> {
    Optional<Category> findBySlug(String slug);
    List<Category> findByParentIdIsNullAndIsActiveTrue();
    List<Category> findByParentIdAndIsActiveTrue(String parentId);
    List<Category> findByIsActiveTrueOrderBySortOrderAsc();
    List<Category> findByIsFeaturedTrueAndIsActiveTrue();
}
