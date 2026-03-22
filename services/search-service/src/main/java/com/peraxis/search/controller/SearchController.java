package com.peraxis.search.controller;

import com.peraxis.search.dto.SearchRequest;
import com.peraxis.search.dto.SearchResponse;
import com.peraxis.search.service.SearchAnalyticsService;
import com.peraxis.search.service.SearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
@Tag(name = "Search", description = "Product search, autocomplete, and facets")
public class SearchController {

    private final SearchService          searchService;
    private final SearchAnalyticsService analyticsService;

    /**
     * Main search endpoint.
     * All parameters are optional — returns all ACTIVE products if no query/filters.
     */
    @GetMapping
    @Operation(summary = "Search products with filters, sorting, and facets")
    public ResponseEntity<SearchResponse> search(
        @RequestParam(defaultValue = "")  String  q,
        @RequestParam(required = false)   String  category,
        @RequestParam(required = false)   String  brand,
        @RequestParam(required = false)   Double  minPrice,
        @RequestParam(required = false)   Double  maxPrice,
        @RequestParam(required = false)   Double  minRating,
        @RequestParam(required = false)   List<String> tags,
        @RequestParam(required = false)   Boolean inStock,
        @RequestParam(required = false)   Boolean isFeatured,
        @RequestParam(required = false)   Boolean isOnSale,
        @RequestParam(defaultValue = "newest") String sort,
        @RequestParam(defaultValue = "0") int     page,
        @RequestParam(defaultValue = "20") int    size,
        @RequestParam(required = false)   String  sessionId,
        @AuthenticationPrincipal UserDetails principal
    ) {
        SearchRequest req = new SearchRequest();
        req.setQuery(q);
        req.setCategory(category);
        req.setBrand(brand);
        if (minPrice != null) req.setMinPrice(java.math.BigDecimal.valueOf(minPrice));
        if (maxPrice != null) req.setMaxPrice(java.math.BigDecimal.valueOf(maxPrice));
        req.setMinRating(minRating);
        req.setTags(tags);
        req.setInStock(inStock);
        req.setIsFeatured(isFeatured);
        req.setIsOnSale(isOnSale);
        req.setSort(sort);
        req.setPage(page);
        req.setPageSize(size);
        req.setSessionId(sessionId);

        SearchResponse resp = searchService.search(req);

        // Async analytics tracking
        String userId = principal != null ? principal.getUsername() : null;
        analyticsService.trackSearch(q, userId, sessionId,
            (int) resp.getTotalHits(), resp.getProcessingTimeMs(), category);

        return ResponseEntity.ok(resp);
    }

    @GetMapping("/suggestions")
    @Operation(summary = "Autocomplete — returns top 5 product name suggestions")
    public ResponseEntity<Map<String, List<String>>> suggestions(
        @RequestParam String q
    ) {
        return ResponseEntity.ok(Map.of("suggestions", searchService.searchSuggestions(q)));
    }

    @GetMapping("/facets")
    @Operation(summary = "Get available filter facets (brands, tags, price stats) for a category")
    public ResponseEntity<Map<String, Object>> facets(
        @RequestParam(required = false) String category
    ) {
        return ResponseEntity.ok(searchService.getFacets(category));
    }

    @PostMapping("/track")
    @Operation(summary = "Track a click on a search result (for analytics)")
    public ResponseEntity<Void> trackClick(
        @RequestParam String q,
        @RequestParam String productId,
        @RequestParam(required = false) String sessionId,
        @AuthenticationPrincipal UserDetails principal
    ) {
        String userId = principal != null ? principal.getUsername() : null;
        analyticsService.trackClick(q, userId, sessionId, productId);
        return ResponseEntity.accepted().build();
    }
}
