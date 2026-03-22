package com.peraxis.order.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class StockCheckResult {
    private boolean available;
    private int     currentStock;
    private String  message;
}
