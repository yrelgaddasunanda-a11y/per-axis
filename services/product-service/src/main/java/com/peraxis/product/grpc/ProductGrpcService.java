package com.peraxis.product.grpc;

import com.peraxis.product.service.ProductService;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;

@Slf4j
@GrpcService
@RequiredArgsConstructor
public class ProductGrpcService extends ProductServiceGrpc.ProductServiceImplBase {

    private final ProductService productService;

    // ── CheckStock ────────────────────────────────────────

    @Override
    public void checkStock(StockCheckRequest req, StreamObserver<StockCheckResponse> resp) {
        try {
            var product = productService.getProductById(req.getProductId());
            int available = req.getVariantId().isBlank()
                ? product.getStock()
                : product.getVariants().stream()
                    .filter(v -> req.getVariantId().equals(v.getId()))
                    .mapToInt(v -> v.getStock()).findFirst().orElse(0);

            boolean isAvailable = available >= req.getQuantity();
            resp.onNext(StockCheckResponse.newBuilder()
                .setAvailable(isAvailable)
                .setCurrentStock(available)
                .setMessage(isAvailable ? "In stock" : "Insufficient stock. Available: " + available)
                .build());
            resp.onCompleted();
        } catch (Exception e) {
            resp.onError(io.grpc.Status.INTERNAL.withDescription(e.getMessage()).asRuntimeException());
        }
    }

    // ── ReserveStock ──────────────────────────────────────

    @Override
    public void reserveStock(StockReservationRequest req, StreamObserver<StockReservationResponse> resp) {
        try {
            for (OrderItem item : req.getItemsList()) {
                productService.updateProductStock(item.getProductId(), item.getVariantId(), -item.getQuantity());
            }
            resp.onNext(StockReservationResponse.newBuilder()
                .setSuccess(true)
                .setReservationId(req.getOrderId())
                .setMessage("Stock reserved for order " + req.getOrderId())
                .build());
            resp.onCompleted();
        } catch (Exception e) {
            resp.onNext(StockReservationResponse.newBuilder()
                .setSuccess(false)
                .setMessage(e.getMessage())
                .build());
            resp.onCompleted();
        }
    }

    // ── ReleaseStock ──────────────────────────────────────

    @Override
    public void releaseStock(StockReleaseRequest req, StreamObserver<Empty> resp) {
        try {
            for (OrderItem item : req.getItemsList()) {
                productService.updateProductStock(item.getProductId(), item.getVariantId(), item.getQuantity());
            }
            log.info("Released stock for order {}", req.getOrderId());
            resp.onNext(Empty.newBuilder().build());
            resp.onCompleted();
        } catch (Exception e) {
            resp.onError(io.grpc.Status.INTERNAL.withDescription(e.getMessage()).asRuntimeException());
        }
    }

    // ── ConfirmStockDeduction ─────────────────────────────

    @Override
    public void confirmStockDeduction(StockConfirmRequest req, StreamObserver<Empty> resp) {
        // Stock was already decremented in ReserveStock — nothing more to do.
        // In a saga with a pending reservation table, you would finalize here.
        log.info("Stock deduction confirmed for order {}", req.getOrderId());
        resp.onNext(Empty.newBuilder().build());
        resp.onCompleted();
    }
}
