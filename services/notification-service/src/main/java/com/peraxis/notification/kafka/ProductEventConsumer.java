package com.peraxis.notification.kafka;

import com.peraxis.notification.service.ResendEmailService;
import com.peraxis.notification.template.EmailTemplates;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Handles product.low_stock and cart.abandoned events.
 * On failure, forwards event to DLQ for replay.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProductEventConsumer {

    private final ResendEmailService emailService;
    private final EmailTemplates     templates;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private static final String DLQ = "peraxis.dlq.product.events";

    @Value("${app.frontend-url}")  private String frontendUrl;
    @Value("${app.admin-emails}")  private String adminEmails;

    // ── product.low_stock ─────────────────────────────────

    @KafkaListener(topics = "product.low_stock", groupId = "notification-service")
    public void onLowStock(@Payload Map<String, Object> event) {
        try {
            String productName = (String) event.getOrDefault("productName", "Unknown Product");
            String sku         = (String) event.getOrDefault("sku", "N/A");
            int    stock       = ((Number) event.getOrDefault("currentStock", 0)).intValue();
            int    threshold   = ((Number) event.getOrDefault("threshold", 10)).intValue();
            String adminUrl    = frontendUrl + "/admin/products/" + event.getOrDefault("productId", "");

            String html = templates.lowStockAlert(productName, sku, stock, threshold, adminUrl);
            String subject = "⚠️ Low Stock Alert: " + productName + " (" + stock + " remaining)";

            Arrays.stream(adminEmails.split(","))
                  .map(String::trim)
                  .filter(e -> !e.isBlank())
                  .forEach(adminEmail ->
                      emailService.sendEmail(adminEmail, subject, html, "LOW_STOCK_ALERT"));

            log.info("Low stock alert sent for product: {} (stock={})", productName, stock);
        } catch (Exception e) {
            log.error("Failed to handle product.low_stock, sending to DLQ: {}", e.getMessage(), e);
            kafkaTemplate.send(DLQ, event);
        }
    }

    // ── cart.abandoned (24-hour delayed email) ────────────

    @KafkaListener(topics = "cart.abandoned", groupId = "notification-service")
    public void onCartAbandoned(@Payload Map<String, Object> event) {
        log.info("Cart abandoned event received — scheduling email in 24 hours");
        sendAbandonedCartEmailAfterDelay(event);
    }

    @Async
    protected void sendAbandonedCartEmailAfterDelay(Map<String, Object> event) {
        try {
            TimeUnit.HOURS.sleep(24);

            String userEmail   = (String) event.get("userEmail");
            String firstName   = (String) event.getOrDefault("firstName", "there");
            String checkoutUrl = frontendUrl + "/cart";
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> items = (List<Map<String, Object>>)
                event.getOrDefault("items", List.of());
            BigDecimal total = new BigDecimal(event.getOrDefault("cartTotal", "0").toString());

            if (userEmail == null || items.isEmpty()) return;

            String html = templates.cartAbandonment(firstName, items, total, checkoutUrl);
            emailService.sendEmail(userEmail,
                "You left something in your cart 🛒",
                html, "CART_ABANDONMENT");
            log.info("Cart abandonment email sent to {}", userEmail);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.error("Failed to send cart abandonment email, sending to DLQ: {}", e.getMessage(), e);
            kafkaTemplate.send(DLQ, event);
        }
    }
}
