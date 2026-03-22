package com.peraxis.product.service;

import com.peraxis.product.document.Product;
import com.peraxis.product.document.Product.*;
import com.peraxis.product.dto.request.CreateProductRequest;
import com.peraxis.product.dto.response.PageResponse;
import com.peraxis.product.exception.ProductNotFoundException;
import com.peraxis.product.kafka.ProductEventProducer;
import com.peraxis.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.*;
import org.springframework.data.domain.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository      productRepository;
    private final CloudinaryService      cloudinaryService;
    private final MeilisearchService     meilisearchService;
    private final ProductEventProducer   eventProducer;

    // ── Create ────────────────────────────────────────────

    public Product createProduct(CreateProductRequest req, List<MultipartFile> images) {
        String slug = generateSlug(req.getName());

        Product product = Product.builder()
            .name(req.getName())
            .slug(slug)
            .description(req.getDescription())
            .shortDescription(req.getShortDescription())
            .categoryId(req.getCategoryId())
            .subcategoryId(req.getSubcategoryId())
            .brandId(req.getBrandId())
            .basePrice(req.getBasePrice())
            .compareAtPrice(req.getCompareAtPrice())
            .stock(req.getStock())
            .lowStockThreshold(req.getLowStockThreshold())
            .tags(req.getTags() != null ? req.getTags() : List.of())
            .status(ProductStatus.ACTIVE)
            .isFeatured(req.isFeatured())
            .isNewArrival(req.isNewArrival())
            .images(new ArrayList<>())
            .variants(buildVariants(req.getVariants()))
            .build();

        // Upload images to Cloudinary
        if (images != null && !images.isEmpty()) {
            product = productRepository.save(product);  // need ID first
            List<ProductImage> uploadedImages = uploadImages(images, product.getId());
            product.setImages(uploadedImages);
        }

        product = productRepository.save(product);
        meilisearchService.indexProduct(toSearchDoc(product));
        eventProducer.publishProductCreated(product);
        return product;
    }

    // ── Update ────────────────────────────────────────────

    @CacheEvict(value = {"products", "productBySlug", "featured", "newArrivals", "bestSellers"},
                allEntries = true)
    public Product updateProduct(String id, CreateProductRequest req, List<MultipartFile> newImages) {
        Product product = findById(id);
        product.setName(req.getName());
        if (!product.getName().equals(req.getName())) {
            product.setSlug(generateSlug(req.getName()));
        }
        product.setDescription(req.getDescription());
        product.setShortDescription(req.getShortDescription());
        product.setCategoryId(req.getCategoryId());
        product.setBrandId(req.getBrandId());
        product.setBasePrice(req.getBasePrice());
        product.setCompareAtPrice(req.getCompareAtPrice());
        product.setStock(req.getStock());
        product.setTags(req.getTags());
        product.setFeatured(req.isFeatured());

        if (newImages != null && !newImages.isEmpty()) {
            List<ProductImage> uploadedImages = uploadImages(newImages, id);
            product.getImages().addAll(uploadedImages);
        }

        Product saved = productRepository.save(product);
        meilisearchService.indexProduct(toSearchDoc(saved));
        eventProducer.publishProductUpdated(saved);
        return saved;
    }

    // ── Soft Delete ───────────────────────────────────────

    @CacheEvict(value = {"products", "productBySlug", "featured", "newArrivals", "bestSellers"},
                allEntries = true)
    public void deleteProduct(String id) {
        Product product = findById(id);
        product.setStatus(ProductStatus.ARCHIVED);
        productRepository.save(product);
        meilisearchService.deleteProduct(id);
        eventProducer.publishProductDeleted(id);
    }

    // ── Read ──────────────────────────────────────────────

    @Cacheable(value = "productBySlug", key = "#slug")
    public Product getProductBySlug(String slug) {
        return productRepository.findBySlug(slug)
            .orElseThrow(() -> new ProductNotFoundException("Product not found: " + slug));
    }

    @Cacheable(value = "products", key = "#id")
    public Product getProductById(String id) {
        return findById(id);
    }

    public PageResponse<Product> listProducts(
        String categoryId, String brandId, BigDecimal minPrice, BigDecimal maxPrice,
        Double minRating, List<String> tags, int page, int size, String sortBy, String sortDir
    ) {
        Sort sort = Sort.by(sortDir.equalsIgnoreCase("asc") ? Sort.Direction.ASC : Sort.Direction.DESC, sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);

        // Build query based on provided filters
        Page<Product> result;
        if (categoryId != null) {
            result = productRepository.findByCategoryIdAndStatus(categoryId, ProductStatus.ACTIVE, pageable);
        } else if (brandId != null) {
            result = productRepository.findByBrandIdAndStatus(brandId, ProductStatus.ACTIVE, pageable);
        } else if (minRating != null) {
            result = productRepository.findByMinRating(minRating, pageable);
        } else {
            result = productRepository.findByStatus(ProductStatus.ACTIVE, pageable);
        }

        return PageResponse.<Product>builder()
            .content(result.getContent())
            .page(page)
            .size(size)
            .totalElements(result.getTotalElements())
            .totalPages(result.getTotalPages())
            .last(result.isLast())
            .first(result.isFirst())
            .build();
    }

    @Cacheable(value = "featured")
    public List<Product> getFeaturedProducts() {
        return productRepository.findByIsFeaturedTrueAndStatus(ProductStatus.ACTIVE);
    }

    @Cacheable(value = "newArrivals")
    public List<Product> getNewArrivals() {
        return productRepository.findByIsNewArrivalTrueAndStatus(
            ProductStatus.ACTIVE, PageRequest.of(0, 20));
    }

    @Cacheable(value = "bestSellers")
    public List<Product> getBestSellers() {
        return productRepository.findByIsBestSellerTrueAndStatus(
            ProductStatus.ACTIVE, PageRequest.of(0, 20));
    }

    public List<Product> getRelatedProducts(String productId) {
        Product product = findById(productId);
        List<String> categoryIds = List.of(product.getCategoryId());
        return productRepository.findRelatedProducts(categoryIds, productId, PageRequest.of(0, 8));
    }

    /** Search via Meilisearch, then fetch full documents from MongoDB. */
    public Map<?, ?> searchProducts(String query, Map<String, Object> filters, int page, int size) {
        return meilisearchService.search(query, filters, page * size, size);
    }

    // ── Stock management ─────────────────────────────────

    @CacheEvict(value = {"products", "productBySlug"}, allEntries = true)
    public void updateProductStock(String productId, String variantId, int delta) {
        Product product = findById(productId);

        if (variantId != null) {
            product.getVariants().stream()
                .filter(v -> variantId.equals(v.getId()))
                .findFirst()
                .ifPresent(v -> v.setStock(v.getStock() + delta));
        } else {
            product.setStock(product.getStock() + delta);
        }

        // Check for low stock
        int currentStock = variantId != null
            ? product.getVariants().stream()
                .filter(v -> variantId.equals(v.getId()))
                .mapToInt(ProductVariant::getStock).sum()
            : product.getStock();

        if (currentStock <= product.getLowStockThreshold()) {
            eventProducer.publishLowStock(productId, currentStock);
        }

        productRepository.save(product);
    }

    // ── Track view ────────────────────────────────────────

    @Async
    public void trackProductView(String productId, String userId, String sessionId) {
        productRepository.findById(productId).ifPresent(p -> {
            // Increment viewCount (no @CacheEvict needed — analytics don't affect main product cache)
            p.setViewCount(p.getViewCount() + 1);
            productRepository.save(p);
            eventProducer.publishProductViewed(productId, userId, sessionId);
        });
    }

    // ── Helpers ───────────────────────────────────────────

    private Product findById(String id) {
        return productRepository.findById(id)
            .orElseThrow(() -> new ProductNotFoundException("Product not found: " + id));
    }

    private List<ProductImage> uploadImages(List<MultipartFile> files, String productId) {
        List<ProductImage> images = new ArrayList<>();
        for (int i = 0; i < files.size(); i++) {
            try {
                var result = cloudinaryService.uploadProductImage(files.get(i), productId);
                images.add(ProductImage.builder()
                    .url(result.getUrl())
                    .publicId(result.getPublicId())
                    .altText("")
                    .isPrimary(i == 0)
                    .order(i)
                    .build());
            } catch (Exception e) {
                log.error("Failed to upload image {}: {}", i, e.getMessage());
            }
        }
        return images;
    }

    private List<ProductVariant> buildVariants(List<CreateProductRequest.VariantRequest> reqs) {
        if (reqs == null || reqs.isEmpty()) return List.of();
        return reqs.stream().map(r -> ProductVariant.builder()
            .id(UUID.randomUUID().toString())
            .name(r.getName())
            .attributes(r.getAttributes())
            .sku(r.getSku())
            .price(r.getPrice())
            .compareAtPrice(r.getCompareAtPrice())
            .stock(r.getStock())
            .build()
        ).collect(Collectors.toList());
    }

    private Map<String, Object> toSearchDoc(Product p) {
        return Map.of(
            "id",           p.getId(),
            "name",         p.getName(),
            "slug",         p.getSlug(),
            "description",  p.getShortDescription() != null ? p.getShortDescription() : "",
            "categoryId",   p.getCategoryId(),
            "brandId",      p.getBrandId(),
            "basePrice",    p.getBasePrice(),
            "status",       p.getStatus().name(),
            "tags",         p.getTags(),
            "isFeatured",   p.isFeatured()
        );
    }

    private String generateSlug(String name) {
        return name.toLowerCase()
            .replaceAll("[^a-z0-9\\s-]", "")
            .replaceAll("\\s+", "-")
            .replaceAll("-+", "-")
            .substring(0, Math.min(name.length(), 200))
            + "-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
