package com.peraxis.inventory.repository;

import com.peraxis.inventory.document.InventoryRecord;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryRepository extends MongoRepository<InventoryRecord, String> {

    Optional<InventoryRecord> findByProductIdAndVariantId(String productId, String variantId);

    Optional<InventoryRecord> findBySku(String sku);

    List<InventoryRecord> findByProductId(String productId);

    // Low-stock: availableStock is a derived field, so we use a raw query via MongoTemplate
    // These methods work with actual stored fields:
    List<InventoryRecord> findByCurrentStockLessThanEqualAndCurrentStockGreaterThan(
        int maxStock, int minStock);
}
