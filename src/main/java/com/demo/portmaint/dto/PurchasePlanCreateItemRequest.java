package com.demo.portmaint.dto;

import java.math.BigDecimal;

public record PurchasePlanCreateItemRequest(
        Long materialId,
        String itemName,
        BigDecimal quantity,
        BigDecimal price
) {
}
