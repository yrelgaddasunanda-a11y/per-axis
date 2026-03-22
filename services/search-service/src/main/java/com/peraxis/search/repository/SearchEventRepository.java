package com.peraxis.search.repository;

import com.peraxis.search.entity.SearchEvent;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface SearchEventRepository extends JpaRepository<SearchEvent, UUID> {

    // ── Top Searches ──────────────────────────────────────
    @Query("""
        SELECT e.query, COUNT(e) AS cnt
        FROM SearchEvent e
        WHERE e.createdAt BETWEEN :from AND :to
        GROUP BY e.query
        ORDER BY cnt DESC
        LIMIT :limit
        """)
    List<Object[]> findTopQueries(@Param("from") Instant from,
                                  @Param("to") Instant to,
                                  @Param("limit") int limit);

    // ── Zero-result searches ───────────────────────────────
    @Query("""
        SELECT e.query, COUNT(e) AS cnt
        FROM SearchEvent e
        WHERE e.resultsCount = 0
          AND e.createdAt BETWEEN :from AND :to
        GROUP BY e.query
        ORDER BY cnt DESC
        LIMIT 20
        """)
    List<Object[]> findZeroResultQueries(@Param("from") Instant from,
                                         @Param("to") Instant to);

    // ── CTR (searches that led to a click) ────────────────
    @Query("SELECT COUNT(e) FROM SearchEvent e WHERE e.clickedProductId IS NOT NULL AND e.createdAt BETWEEN :from AND :to")
    long countClicked(@Param("from") Instant from, @Param("to") Instant to);

    @Query("SELECT COUNT(e) FROM SearchEvent e WHERE e.createdAt BETWEEN :from AND :to")
    long countTotal(@Param("from") Instant from, @Param("to") Instant to);

    // ── Total unique searchers ────────────────────────────
    @Query("SELECT COUNT(DISTINCT e.userId) FROM SearchEvent e WHERE e.createdAt BETWEEN :from AND :to")
    long countUniqueSearchers(@Param("from") Instant from, @Param("to") Instant to);
}
