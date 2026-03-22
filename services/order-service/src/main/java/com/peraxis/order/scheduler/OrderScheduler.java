package com.peraxis.order.scheduler;

import com.peraxis.order.entity.Order;
import com.peraxis.order.repository.OrderRepository;
import com.peraxis.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderScheduler {

    private final OrderRepository orderRepository;
    private final OrderService    orderService;

    @Value("${order.auto-cancel-minutes:30}")
    private int autoCancelMinutes;

    /**
     * Every hour: find PENDING orders older than {autoCancelMinutes} without a paymentId
     * and auto-cancel them, releasing the reserved stock.
     */
    @Scheduled(fixedDelay = 3_600_000)     // every 1 hour
    public void autoCancelStaleOrders() {
        Instant cutoff = Instant.now().minusSeconds(autoCancelMinutes * 60L);
        List<Order> stale = orderRepository.findStalePendingOrders(cutoff);

        if (stale.isEmpty()) {
            log.debug("Auto-cancel job: no stale orders found");
            return;
        }

        log.info("Auto-cancelling {} stale PENDING orders", stale.size());
        for (Order order : stale) {
            try {
                orderService.cancelOrder(
                    order.getId(),
                    "Auto-cancelled: payment not received within " + autoCancelMinutes + " minutes",
                    null,
                    true
                );
                log.info("Auto-cancelled order {}", order.getOrderNumber());
            } catch (Exception e) {
                log.error("Failed to auto-cancel order {}: {}", order.getOrderNumber(), e.getMessage());
            }
        }
    }

    /**
     * Every day at midnight: log daily order summary stats.
     * In production, persist this to an analytics DB/table or emit a Kafka event.
     */
    @Scheduled(cron = "0 0 0 * * *")
    public void generateDailyStats() {
        Instant from = Instant.now().minusSeconds(86400);
        Instant to   = Instant.now();

        long total    = orderRepository.countOrders(from, to);
        var revenue   = orderRepository.sumRevenue(from, to);
        var avgValue  = orderRepository.averageOrderValue(from, to);

        log.info("Daily Order Stats — Orders: {}, Revenue: ₹{}, Avg: ₹{}", total, revenue, avgValue);
        // TODO: publish to analytics Kafka topic or persist to analytics table
    }
}
