package com.peraxis.inventory.controller;

import com.peraxis.inventory.dto.InventoryReportItem;
import com.peraxis.inventory.dto.StockCheckResponse;
import com.peraxis.inventory.dto.UpdateStockRequest;
import com.peraxis.inventory.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/inventory")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Inventory Admin", description = "Admin APIs for stock management and reporting")
public class InventoryAdminController {

    private final InventoryService inventoryService;

    // ── Full inventory report ──────────────────────────────────

    @GetMapping
    @Operation(summary = "Get all inventory records")
    public ResponseEntity<List<InventoryReportItem>> getAllInventory() {
        return ResponseEntity.ok(inventoryService.getInventoryReport());
    }

    @GetMapping("/report")
    @Operation(summary = "Full inventory report (same as GET /)")
    public ResponseEntity<List<InventoryReportItem>> getInventoryReport() {
        return ResponseEntity.ok(inventoryService.getInventoryReport());
    }

    // ── Stock status filters ────────────────────────────────────

    @GetMapping("/low-stock")
    @Operation(summary = "Get all products with stock below their threshold")
    public ResponseEntity<List<InventoryReportItem>> getLowStock() {
        return ResponseEntity.ok(inventoryService.getLowStockProducts());
    }

    @GetMapping("/out-of-stock")
    @Operation(summary = "Get all out-of-stock products")
    public ResponseEntity<List<InventoryReportItem>> getOutOfStock() {
        return ResponseEntity.ok(inventoryService.getOutOfStockProducts());
    }

    // ── Stock check (internal / gateway) ──────────────────────

    @GetMapping("/check/{productId}/{variantId}")
    @Operation(summary = "Check stock availability for a product variant")
    public ResponseEntity<StockCheckResponse> checkStock(
            @PathVariable String productId,
            @PathVariable String variantId,
            @RequestParam(defaultValue = "1") int quantity) {
        return ResponseEntity.ok(inventoryService.checkStock(productId, variantId, quantity));
    }

    // ── Update stock (admin) ───────────────────────────────────

    @PutMapping("/{productId}/{variantId}")
    @Operation(summary = "Set absolute stock quantity for a product variant")
    public ResponseEntity<InventoryReportItem> updateStock(
            @PathVariable String productId,
            @PathVariable String variantId,
            @Valid @RequestBody UpdateStockRequest request) {
        request.setProductId(productId);
        request.setVariantId(variantId);
        return ResponseEntity.ok(inventoryService.updateStock(request));
    }

    @PutMapping
    @Operation(summary = "Update stock from request body (productId+variantId in body)")
    public ResponseEntity<InventoryReportItem> updateStockFromBody(
            @Valid @RequestBody UpdateStockRequest request) {
        return ResponseEntity.ok(inventoryService.updateStock(request));
    }
}
