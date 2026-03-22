package com.peraxis.product.controller;

import com.peraxis.product.document.Category;
import com.peraxis.product.document.Brand;
import com.peraxis.product.repository.CategoryRepository;
import com.peraxis.product.repository.BrandRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Tag(name = "Catalog", description = "Categories and brands")
public class CatalogController {

    private final CategoryRepository categoryRepository;
    private final BrandRepository    brandRepository;

    // ── Categories ────────────────────────────────────────

    @GetMapping("/api/categories")
    @Operation(summary = "List all active root categories")
    public ResponseEntity<List<Category>> listCategories() {
        return ResponseEntity.ok(categoryRepository.findByParentIdIsNullAndIsActiveTrue());
    }

    @GetMapping("/api/categories/{slug}")
    @Operation(summary = "Get category by slug")
    public ResponseEntity<Category> getCategoryBySlug(@PathVariable String slug) {
        return categoryRepository.findBySlug(slug)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/api/categories/{slug}/subcategories")
    @Operation(summary = "Get subcategories of a category")
    public ResponseEntity<List<Category>> getSubcategories(@PathVariable String slug) {
        return categoryRepository.findBySlug(slug)
            .map(cat -> ResponseEntity.ok(categoryRepository.findByParentIdAndIsActiveTrue(cat.getId())))
            .orElse(ResponseEntity.notFound().build());
    }

    // ── Brands ────────────────────────────────────────────

    @GetMapping("/api/brands")
    @Operation(summary = "List all active brands")
    public ResponseEntity<List<Brand>> listBrands() {
        return ResponseEntity.ok(brandRepository.findByIsActiveTrueOrderByNameAsc());
    }

    @GetMapping("/api/brands/featured")
    @Operation(summary = "Get featured brands")
    public ResponseEntity<List<Brand>> getFeaturedBrands() {
        return ResponseEntity.ok(brandRepository.findByIsFeaturedTrueAndIsActiveTrue());
    }
}
