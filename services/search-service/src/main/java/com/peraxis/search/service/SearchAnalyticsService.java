package com.peraxis.search.service;

import com.peraxis.search.entity.SearchEvent;
import com.peraxis.search.repository.SearchEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SearchAnalyticsService {

    private final SearchEventRepository searchEventRepository;

    @Value("${analytics.top-searches-limit:20}") private int topSearchesLimit;

    // ── Track search event ────────────────────────────────

    @Async
    @Transactional
    public void trackSearch(String query, String userId, String sessionId,
                            int resultsCount, long processingTimeMs,
                            String categoryFilter) {
        if (query == null || query.isBlank()) return;
        searchEventRepository.save(SearchEvent.builder()
            .query(query.toLowerCase().trim())
            .userId(userId)
            .sessionId(sessionId)
            .resultsCount(resultsCount)
            .processingTimeMs(processingTimeMs)
            .categoryFilter(categoryFilter)
            .build());
    }

    // ── Track click (after search) ────────────────────────

    @Async
    @Transactional
    public void trackClick(String query, String userId, String sessionId, String clickedProductId) {
        // Find the most recent matching search event and update it
        // Simplified: create a new click-attributed search event
        if (query == null || clickedProductId == null) return;
        searchEventRepository.save(SearchEvent.builder()
            .query(query.toLowerCase().trim())
            .userId(userId)
            .sessionId(sessionId)
            .resultsCount(-1)   // -1 means this is a click tracking event
            .clickedProductId(clickedProductId)
            .build());
    }

    // ── Analytics Queries ─────────────────────────────────

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getTopSearches(int limit, Instant from, Instant to) {
        return searchEventRepository.findTopQueries(from, to, Math.min(limit, topSearchesLimit))
            .stream()
            .map(row -> Map.of(
                "query", row[0],
                "count", row[1]
            ))
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getZeroResultSearches(Instant from, Instant to) {
        return searchEventRepository.findZeroResultQueries(from, to)
            .stream()
            .map(row -> Map.of(
                "query", row[0],
                "count", row[1]
            ))
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getSearchConversionRate(Instant from, Instant to) {
        long total    = searchEventRepository.countTotal(from, to);
        long clicked  = searchEventRepository.countClicked(from, to);
        long unique   = searchEventRepository.countUniqueSearchers(from, to);
        double ctr    = total > 0 ? (clicked * 100.0 / total) : 0.0;

        return Map.of(
            "totalSearches",     total,
            "totalClicks",       clicked,
            "uniqueSearchers",   unique,
            "clickThroughRate",  Math.round(ctr * 100.0) / 100.0 + "%",
            "from",              from.toString(),
            "to",                to.toString()
        );
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getFullAnalytics(Instant from, Instant to) {
        return Map.of(
            "topSearches",         getTopSearches(topSearchesLimit, from, to),
            "zeroResultSearches",  getZeroResultSearches(from, to),
            "conversionRate",      getSearchConversionRate(from, to)
        );
    }
}
