package com.demo.portmaint.dto;

import java.math.BigDecimal;

public record MaterialConsumeRequest(
        Long materialId,
        BigDecimal quantity
) {
}
