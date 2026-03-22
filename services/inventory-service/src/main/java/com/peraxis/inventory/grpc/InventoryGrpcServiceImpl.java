package com.peraxis.inventory.grpc;

import com.peraxis.inventory.document.StockReservation;
import com.peraxis.inventory.dto.StockCheckResponse;
import com.peraxis.inventory.kafka.event.OrderCreatedEvent;
import com.peraxis.inventory.service.InventoryService;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;

import java.util.List;
import java.util.stream.Collectors;

@GrpcService
@RequiredArgsConstructor
@Slf4j
public class InventoryGrpcServiceImpl extends InventoryGrpcServiceGrpc.InventoryGrpcServiceImplBase {

    private final InventoryService inventoryService;

    @Override
    public void checkStock(CheckStockRequest request,
                           StreamObserver<CheckStockResponse> responseObserver) {
        log.debug("gRPC checkStock productId={} variantId={} qty={}",
            request.getProductId(), request.getVariantId(), request.getQuantity());
        try {
            StockCheckResponse res = inventoryService.checkStock(
                request.getProductId(), request.getVariantId(), request.getQuantity());

            responseObserver.onNext(CheckStockResponse.newBuilder()
                .setAvailable(res.isAvailable())
                .setCurrentStock(res.getCurrentStock())
                .setReservedStock(res.getReservedStock())
                .setAvailableStock(res.getAvailableStock())
                .setLowStock(res.isLowStock())
                .setOutOfStock(res.isOutOfStock())
                .build());
        } catch (Exception e) {
            responseObserver.onNext(CheckStockResponse.newBuilder()
                .setAvailable(false).setOutOfStock(true).build());
        }
        responseObserver.onCompleted();
    }

    @Override
    public void reserveStock(ReserveStockRequest request,
                             StreamObserver<ReserveStockResponse> responseObserver) {
        log.debug("gRPC reserveStock orderId={}", request.getOrderId());
        try {
            List<OrderCreatedEvent.OrderItem> items = request.getItemsList().stream()
                .map(i -> new OrderCreatedEvent.OrderItem(
                    i.getProductId(), i.getVariantId(), i.getSku(), i.getQuantity()))
                .collect(Collectors.toList());

            inventoryService.reserveStock(request.getOrderId(), items);
            responseObserver.onNext(ReserveStockResponse.newBuilder()
                .setSuccess(true).setMessage("Stock reserved").build());
        } catch (Exception e) {
            responseObserver.onNext(ReserveStockResponse.newBuilder()
                .setSuccess(false).setMessage(e.getMessage()).build());
        }
        responseObserver.onCompleted();
    }

    @Override
    public void confirmStock(OrderIdRequest request,
                             StreamObserver<ConfirmStockResponse> responseObserver) {
        log.debug("gRPC confirmStock orderId={}", request.getOrderId());
        try {
            inventoryService.confirmReservation(request.getOrderId());
            responseObserver.onNext(ConfirmStockResponse.newBuilder().setSuccess(true).build());
        } catch (Exception e) {
            responseObserver.onNext(ConfirmStockResponse.newBuilder().setSuccess(false).build());
        }
        responseObserver.onCompleted();
    }

    @Override
    public void releaseStock(OrderIdRequest request,
                             StreamObserver<ReleaseStockResponse> responseObserver) {
        log.debug("gRPC releaseStock orderId={}", request.getOrderId());
        try {
            inventoryService.releaseReservation(request.getOrderId());
            responseObserver.onNext(ReleaseStockResponse.newBuilder().setSuccess(true).build());
        } catch (Exception e) {
            responseObserver.onNext(ReleaseStockResponse.newBuilder().setSuccess(false).build());
        }
        responseObserver.onCompleted();
    }
}
