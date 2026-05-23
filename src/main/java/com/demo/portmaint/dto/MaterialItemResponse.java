package com.demo.portmaint.dto;

import java.math.BigDecimal;

public record MaterialItemResponse(
        Long id,
        String name,
        String specification,
        String unit,
        BigDecimal stock,
        BigDecimal price,
        String status
) {
}
