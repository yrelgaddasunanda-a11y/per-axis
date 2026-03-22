package com.peraxis.search.controller;

import com.peraxis.search.service.SearchAnalyticsService;
import com.peraxis.search.service.SearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/search")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin - Search", description = "Admin search management and analytics")
@SecurityRequirement(name = "bearerAuth")
public class AdminSearchController {

    private final SearchService          searchService;
    private final SearchAnalyticsService analyticsService;

    @PostMapping("/reindex")
    @Operation(summary = "Trigger full reindex — fetches all products from product-service and re-syncs to Meilisearch")
    public ResponseEntity<Map<String, Object>> reindex() {
        // Run synchronously so admin gets the result
        return ResponseEntity.ok(searchService.reindexAll());
    }

    @GetMapping("/analytics")
    @Operation(summary = "Get search analytics (top searches, zero results, CTR) for a date range")
    public ResponseEntity<Map<String, Object>> getAnalytics(
        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        Instant fromInst = from != null
            ? from.atStartOfDay(ZoneOffset.UTC).toInstant()
            : Instant.now().minusSeconds(86400L * 30);
        Instant toInst = to != null
            ? to.atStartOfDay(ZoneOffset.UTC).toInstant()
            : Instant.now();

        return ResponseEntity.ok(analyticsService.getFullAnalytics(fromInst, toInst));
    }
}
