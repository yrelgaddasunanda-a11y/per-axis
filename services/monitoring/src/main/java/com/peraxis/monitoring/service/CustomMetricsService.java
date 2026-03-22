package com.peraxis.monitoring.service;

import io.micrometer.core.instrument.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Registers and provides Per-axis custom Micrometer gauges.
 * Counters / timers are auto-registered by Spring's Actuator HTTP observation.
 * These gauges expose business-level SLIs.
 */
@Service
@Slf4j
public class CustomMetricsService {

    // Gauge backing values (AtomicLong so gauges reflect live values)
    private final AtomicLong activeCartsCount            = new AtomicLong(0);
    private final AtomicLong pendingOrdersCount          = new AtomicLong(0);
    private final AtomicLong recommendationCacheHits     = new AtomicLong(0);
    private final AtomicLong recommendationCacheMisses   = new AtomicLong(0);
    private final AtomicLong openSupportTickets          = new AtomicLong(0);

    // Counters (monotonically increasing)
    private final Counter paymentSuccessCounter;
    private final Counter paymentFailureCounter;
    private final Counter registrationCounter;

    public CustomMetricsService(MeterRegistry registry) {
        // Gauges
        Gauge.builder("peraxis.active.carts",            activeCartsCount,          AtomicLong::get).description("Number of active shopping carts").register(registry);
        Gauge.builder("peraxis.pending.orders",          pendingOrdersCount,         AtomicLong::get).description("Orders in PENDING status").register(registry);
        Gauge.builder("peraxis.recommendation.cache.hits", recommendationCacheHits,  AtomicLong::get).description("Recommendation cache hits since startup").register(registry);
        Gauge.builder("peraxis.recommendation.cache.misses", recommendationCacheMisses, AtomicLong::get).description("Recommendation cache misses since startup").register(registry);
        Gauge.builder("peraxis.open.support.tickets",   openSupportTickets,         AtomicLong::get).description("Open support tickets").register(registry);

        // Counters
        paymentSuccessCounter = Counter.builder("peraxis.payments.success").description("Successful payments").register(registry);
        paymentFailureCounter = Counter.builder("peraxis.payments.failure").description("Failed payments").register(registry);
        registrationCounter   = Counter.builder("peraxis.user.registrations").description("Total user registrations").register(registry);
    }

    // ── Active carts ─────────────────────────────────────────────────────────
    public void incrementActiveCarts()   { activeCartsCount.incrementAndGet(); }
    public void decrementActiveCarts()   { activeCartsCount.decrementAndGet(); }
    public void setActiveCarts(long n)   { activeCartsCount.set(n); }

    // ── Pending orders ───────────────────────────────────────────────────────
    public void incrementPendingOrders() { pendingOrdersCount.incrementAndGet(); }
    public void decrementPendingOrders() { pendingOrdersCount.decrementAndGet(); }
    public void setPendingOrders(long n) { pendingOrdersCount.set(n); }

    // ── Recommendation cache ─────────────────────────────────────────────────
    public void recordCacheHit()         { recommendationCacheHits.incrementAndGet(); }
    public void recordCacheMiss()        { recommendationCacheMisses.incrementAndGet(); }

    // ── Support tickets ──────────────────────────────────────────────────────
    public void incrementOpenTickets()   { openSupportTickets.incrementAndGet(); }
    public void decrementOpenTickets()   { openSupportTickets.decrementAndGet(); }

    // ── Counters ─────────────────────────────────────────────────────────────
    public void recordPaymentSuccess()   { paymentSuccessCounter.increment(); }
    public void recordPaymentFailure()   { paymentFailureCounter.increment(); }
    public void recordRegistration()     { registrationCounter.increment(); }
}
