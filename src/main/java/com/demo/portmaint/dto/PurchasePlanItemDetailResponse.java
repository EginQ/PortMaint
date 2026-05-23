package com.demo.portmaint.dto;

import java.math.BigDecimal;

public record PurchasePlanItemDetailResponse(
        Long id,
        String itemName,
        BigDecimal quantity,
        BigDecimal price,
        BigDecimal total
) {
}
