package com.peraxis.inventory.service;

import com.peraxis.inventory.document.InventoryRecord;
import com.peraxis.inventory.document.InventoryRecord.RestockEntry;
import com.peraxis.inventory.document.StockReservation;
import com.peraxis.inventory.document.StockReservation.ReservationStatus;
import com.peraxis.inventory.dto.InventoryReportItem;
import com.peraxis.inventory.dto.StockCheckResponse;
import com.peraxis.inventory.dto.UpdateStockRequest;
import com.peraxis.inventory.exception.InsufficientStockException;
import com.peraxis.inventory.exception.ResourceNotFoundException;
import com.peraxis.inventory.kafka.event.OrderCreatedEvent;
import com.peraxis.inventory.repository.InventoryRepository;
import com.peraxis.inventory.repository.StockReservationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final StockReservationRepository reservationRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${inventory.reservation.expiry-minutes:30}")
    private int expiryMinutes;

    @Value("${inventory.low-stock.default-threshold:10}")
    private int defaultLowStockThreshold;

    // ─── Stock Check ──────────────────────────────────────────

    public StockCheckResponse checkStock(String productId, String variantId, int quantity) {
        InventoryRecord rec = findRecord(productId, variantId);
        return StockCheckResponse.builder()
            .productId(rec.getProductId())
            .variantId(rec.getVariantId())
            .sku(rec.getSku())
            .available(rec.getAvailableStock() >= quantity)
            .currentStock(rec.getCurrentStock())
            .reservedStock(rec.getReservedStock())
            .availableStock(rec.getAvailableStock())
            .lowStock(rec.isLowStock())
            .outOfStock(rec.isOutOfStock())
            .build();
    }

    // ─── Reserve Stock ────────────────────────────────────────

    public StockReservation reserveStock(String orderId,
                                         List<OrderCreatedEvent.OrderItem> items) {
        // 1. Validate all items have sufficient stock
        for (OrderCreatedEvent.OrderItem item : items) {
            InventoryRecord rec = findRecord(item.getProductId(), item.getVariantId());
            if (rec.getAvailableStock() < item.getQuantity()) {
                throw new InsufficientStockException(
                    String.format("Insufficient stock for productId=%s variantId=%s (need %d have %d)",
                        item.getProductId(), item.getVariantId(),
                        item.getQuantity(), rec.getAvailableStock()));
            }
        }

        // 2. Increment reservedStock for each item
        for (OrderCreatedEvent.OrderItem item : items) {
            InventoryRecord rec = findRecord(item.getProductId(), item.getVariantId());
            rec.setReservedStock(rec.getReservedStock() + item.getQuantity());
            inventoryRepository.save(rec);
        }

        // 3. Create reservation document
        List<StockReservation.ReservationItem> reservationItems = items.stream()
            .map(i -> StockReservation.ReservationItem.builder()
                .productId(i.getProductId())
                .variantId(i.getVariantId())
                .sku(i.getSku())
                .quantity(i.getQuantity())
                .build())
            .collect(Collectors.toList());

        StockReservation reservation = StockReservation.builder()
            .orderId(orderId)
            .items(reservationItems)
            .status(ReservationStatus.RESERVED)
            .expiresAt(Instant.now().plusSeconds(expiryMinutes * 60L))
            .build();

        StockReservation saved = reservationRepository.save(reservation);
        log.info("Reserved stock for orderId={} expiresAt={}", orderId, saved.getExpiresAt());
        return saved;
    }

    // ─── Confirm Reservation ──────────────────────────────────

    public void confirmReservation(String orderId) {
        StockReservation reservation = findReservationOrThrow(orderId);
        if (reservation.getStatus() != ReservationStatus.RESERVED) {
            log.warn("Reservation orderId={} is already {}", orderId, reservation.getStatus());
            return;
        }

        for (StockReservation.ReservationItem item : reservation.getItems()) {
            InventoryRecord rec = findRecord(item.getProductId(), item.getVariantId());
            // Move from reserved → sold
            rec.setCurrentStock(rec.getCurrentStock() - item.getQuantity());
            rec.setReservedStock(Math.max(0, rec.getReservedStock() - item.getQuantity()));
            rec.setTotalSold(rec.getTotalSold() + item.getQuantity());
            inventoryRepository.save(rec);

            // Check and publish alerts
            publishAlertIfNeeded(rec);
        }

        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservationRepository.save(reservation);
        log.info("Confirmed reservation for orderId={}", orderId);
    }

    // ─── Release Reservation ─────────────────────────────────

    public void releaseReservation(String orderId) {
        StockReservation reservation = reservationRepository.findByOrderId(orderId)
            .orElse(null);
        if (reservation == null || reservation.getStatus() != ReservationStatus.RESERVED) {
            log.warn("No active reservation to release for orderId={}", orderId);
            return;
        }

        for (StockReservation.ReservationItem item : reservation.getItems()) {
            inventoryRepository.findByProductIdAndVariantId(item.getProductId(), item.getVariantId())
                .ifPresent(rec -> {
                    rec.setReservedStock(Math.max(0, rec.getReservedStock() - item.getQuantity()));
                    inventoryRepository.save(rec);
                });
        }

        reservation.setStatus(ReservationStatus.RELEASED);
        reservationRepository.save(reservation);
        log.info("Released reservation for orderId={}", orderId);
    }

    // ─── Admin: Update Stock ──────────────────────────────────

    public InventoryReportItem updateStock(UpdateStockRequest request) {
        InventoryRecord rec = inventoryRepository
            .findByProductIdAndVariantId(request.getProductId(), request.getVariantId())
            .orElse(InventoryRecord.builder()
                .productId(request.getProductId())
                .variantId(request.getVariantId())
                .reservedStock(0)
                .totalSold(0)
                .lowStockThreshold(defaultLowStockThreshold)
                .build());

        int delta = request.getQuantity() - rec.getCurrentStock();
        rec.setCurrentStock(request.getQuantity());

        if (request.getWarehouseLocation() != null)  rec.setWarehouseLocation(request.getWarehouseLocation());
        if (request.getLowStockThreshold() != null)  rec.setLowStockThreshold(request.getLowStockThreshold());

        if (delta > 0) {
            rec.setLastRestockedAt(Instant.now());
            rec.getRestockHistory().add(RestockEntry.builder()
                .quantity(delta)
                .date(Instant.now())
                .note(request.getNote() != null ? request.getNote() : "Manual adjustment")
                .build());

            // Publish restocked event
            kafkaTemplate.send("product.restocked", rec.getProductId(), Map.of(
                "productId", rec.getProductId(),
                "variantId", rec.getVariantId() != null ? rec.getVariantId() : "",
                "quantity", delta,
                "newStock", rec.getCurrentStock()
            ));
        }

        inventoryRepository.save(rec);
        log.info("Updated stock: productId={} variantId={} newStock={} delta={}",
            rec.getProductId(), rec.getVariantId(), rec.getCurrentStock(), delta);

        return toReportItem(rec);
    }

    // ─── Reports ─────────────────────────────────────────────

    public List<InventoryReportItem> getInventoryReport() {
        return inventoryRepository.findAll().stream()
            .map(this::toReportItem).collect(Collectors.toList());
    }

    public List<InventoryReportItem> getLowStockProducts() {
        return inventoryRepository.findAll().stream()
            .filter(InventoryRecord::isLowStock)
            .map(this::toReportItem).collect(Collectors.toList());
    }

    public List<InventoryReportItem> getOutOfStockProducts() {
        return inventoryRepository.findAll().stream()
            .filter(InventoryRecord::isOutOfStock)
            .map(this::toReportItem).collect(Collectors.toList());
    }

    // ─── Scheduled Jobs ──────────────────────────────────────

    /** Every 5 minutes: expire stale RESERVED reservations */
    @Scheduled(fixedRateString = "PT5M")
    public void expireStaleReservations() {
        List<StockReservation> expired = reservationRepository
            .findByStatusAndExpiresAtBefore(ReservationStatus.RESERVED, Instant.now());

        if (expired.isEmpty()) return;
        log.info("Expiring {} stale reservations", expired.size());

        for (StockReservation res : expired) {
            try {
                releaseReservation(res.getOrderId());
                log.info("Expired reservation orderId={}", res.getOrderId());
            } catch (Exception e) {
                log.error("Failed to expire reservation orderId={}: {}", res.getOrderId(), e.getMessage());
            }
        }
    }

    /** Every hour: publish low-stock Kafka events for monitoring */
    @Scheduled(fixedRateString = "PT1H")
    public void publishLowStockAlerts() {
        List<InventoryRecord> lowStock = inventoryRepository.findAll().stream()
            .filter(InventoryRecord::isLowStock).collect(Collectors.toList());

        for (InventoryRecord rec : lowStock) {
            kafkaTemplate.send("product.low_stock", rec.getProductId(), Map.of(
                "productId",      rec.getProductId(),
                "variantId",      rec.getVariantId() != null ? rec.getVariantId() : "",
                "availableStock", rec.getAvailableStock(),
                "threshold",      rec.getLowStockThreshold()
            ));
        }

        if (!lowStock.isEmpty()) {
            log.info("Published low-stock alerts for {} products", lowStock.size());
        }
    }

    // ─── Helpers ─────────────────────────────────────────────

    private InventoryRecord findRecord(String productId, String variantId) {
        return inventoryRepository.findByProductIdAndVariantId(productId, variantId)
            .orElseThrow(() -> new ResourceNotFoundException(
                "Inventory record not found: productId=" + productId + ", variantId=" + variantId));
    }

    private StockReservation findReservationOrThrow(String orderId) {
        return reservationRepository.findByOrderId(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("No reservation for orderId=" + orderId));
    }

    private void publishAlertIfNeeded(InventoryRecord rec) {
        if (rec.isOutOfStock()) {
            kafkaTemplate.send("product.out_of_stock", rec.getProductId(), Map.of(
                "productId", rec.getProductId(),
                "variantId", rec.getVariantId() != null ? rec.getVariantId() : ""
            ));
        } else if (rec.isLowStock()) {
            kafkaTemplate.send("product.low_stock", rec.getProductId(), Map.of(
                "productId",      rec.getProductId(),
                "variantId",      rec.getVariantId() != null ? rec.getVariantId() : "",
                "availableStock", rec.getAvailableStock(),
                "threshold",      rec.getLowStockThreshold()
            ));
        }
    }

    public InventoryReportItem toReportItem(InventoryRecord rec) {
        return InventoryReportItem.builder()
            .productId(rec.getProductId())
            .variantId(rec.getVariantId())
            .sku(rec.getSku())
            .currentStock(rec.getCurrentStock())
            .reservedStock(rec.getReservedStock())
            .availableStock(rec.getAvailableStock())
            .totalSold(rec.getTotalSold())
            .lowStockThreshold(rec.getLowStockThreshold())
            .lowStock(rec.isLowStock())
            .outOfStock(rec.isOutOfStock())
            .warehouseLocation(rec.getWarehouseLocation())
            .lastRestockedAt(rec.getLastRestockedAt())
            .updatedAt(rec.getUpdatedAt())
            .build();
    }
}
