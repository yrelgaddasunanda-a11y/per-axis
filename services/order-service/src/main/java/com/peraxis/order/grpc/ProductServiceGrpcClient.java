package com.peraxis.order.grpc;

import com.peraxis.order.dto.StockCheckResult;
import io.grpc.StatusRuntimeException;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * gRPC client for product-service stock operations.
 *
 * Each public method is decorated with @Retryable so that transient network
 * or UNAVAILABLE status errors are automatically retried up to 3 times with
 * an exponential backoff (500 ms → 1 s → 2 s, capped at 3 s).
 */
@Slf4j
@Component
public class ProductServiceGrpcClient {

    @GrpcClient("product-service")
    private ProductServiceGrpc.ProductServiceBlockingStub productStub;

    /**
     * Check if a product/variant has enough stock.
     */
    @Retryable(
        retryFor  = { StatusRuntimeException.class },
        maxAttempts = 3,
        backoff   = @Backoff(delay = 500, multiplier = 2.0, maxDelay = 3000)
    )
    public StockCheckResult checkStock(String productId, String variantId, int quantity) {
        try {
            StockCheckRequest.Builder req = StockCheckRequest.newBuilder()
                .setProductId(productId)
                .setQuantity(quantity);
            if (variantId != null) req.setVariantId(variantId);

            StockCheckResponse resp = productStub.checkStock(req.build());
            return new StockCheckResult(resp.getAvailable(), resp.getCurrentStock(), resp.getMessage());
        } catch (StatusRuntimeException e) {
            log.error("gRPC checkStock failed for {}: {}", productId, e.getMessage());
            throw e; // rethrow so @Retryable can intercept
        }
    }

    /**
     * Reserve stock for all items in an order.
     * Returns true if reservation succeeded for ALL items.
     */
    @Retryable(
        retryFor  = { StatusRuntimeException.class },
        maxAttempts = 3,
        backoff   = @Backoff(delay = 500, multiplier = 2.0, maxDelay = 3000)
    )
    public boolean reserveStock(String orderId, List<Map<String, Object>> items) {
        try {
            StockReservationRequest.Builder req = StockReservationRequest.newBuilder()
                .setOrderId(orderId);

            for (Map<String, Object> item : items) {
                OrderItem.Builder gi = OrderItem.newBuilder()
                    .setProductId((String) item.get("productId"))
                    .setQuantity((Integer) item.get("quantity"));
                String variantId = (String) item.get("variantId");
                if (variantId != null) gi.setVariantId(variantId);
                req.addItems(gi.build());
            }

            StockReservationResponse resp = productStub.reserveStock(req.build());
            if (!resp.getSuccess()) {
                log.warn("Stock reservation failed for order {}: {}", orderId, resp.getMessage());
            }
            return resp.getSuccess();
        } catch (StatusRuntimeException e) {
            log.error("gRPC reserveStock failed for order {}: {}", orderId, e.getMessage());
            throw e; // rethrow so @Retryable can intercept
        }
    }

    /**
     * Release previously reserved stock (called on order cancellation/payment failure).
     */
    @Retryable(
        retryFor  = { StatusRuntimeException.class },
        maxAttempts = 3,
        backoff   = @Backoff(delay = 500, multiplier = 2.0, maxDelay = 3000)
    )
    public void releaseStock(String orderId, List<Map<String, Object>> items) {
        try {
            StockReleaseRequest.Builder req = StockReleaseRequest.newBuilder().setOrderId(orderId);
            for (Map<String, Object> item : items) {
                OrderItem.Builder gi = OrderItem.newBuilder()
                    .setProductId((String) item.get("productId"))
                    .setQuantity((Integer) item.get("quantity"));
                String variantId = (String) item.get("variantId");
                if (variantId != null) gi.setVariantId(variantId);
                req.addItems(gi.build());
            }
            productStub.releaseStock(req.build());
            log.info("Released stock for order {}", orderId);
        } catch (StatusRuntimeException e) {
            log.error("gRPC releaseStock failed for order {}: {}", orderId, e.getMessage());
            throw e; // rethrow so @Retryable can intercept
        }
    }

    /**
     * Permanently confirm stock deduction after payment.
     * Not retried — idempotency must be handled at the product-service level.
     */
    public void confirmStockDeduction(String orderId) {
        try {
            productStub.confirmStockDeduction(StockConfirmRequest.newBuilder().setOrderId(orderId).build());
        } catch (StatusRuntimeException e) {
            log.error("gRPC confirmStockDeduction failed for order {}: {}", orderId, e.getMessage());
        }
    }
}
