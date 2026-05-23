package com.demo.portmaint.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MaterialUsageItemResponse(
        Long id,
        Long recordId,
        Long equipId,
        String equipmentName,
        Long materialId,
        String materialName,
        String specification,
        BigDecimal quantity,
        BigDecimal price,
        BigDecimal total,
        String usageType,
        LocalDateTime createTime
) {
}
