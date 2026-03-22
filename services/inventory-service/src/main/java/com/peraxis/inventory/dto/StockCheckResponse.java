package com.peraxis.inventory.dto;

import lombok.Builder;
import lombok.Data;

@Data @Builder
public class StockCheckResponse {
    private String productId;
    private String variantId;
    private String sku;
    private boolean available;
    private int currentStock;
    private int reservedStock;
    private int availableStock;
    private boolean lowStock;
    private boolean outOfStock;
}
