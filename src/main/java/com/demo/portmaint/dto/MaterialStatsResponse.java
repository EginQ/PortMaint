package com.demo.portmaint.dto;

import java.math.BigDecimal;
import java.util.List;

public record MaterialStatsResponse(
        long totalUsageCount,
        BigDecimal totalQuantity,
        BigDecimal totalCost,
        long distinctMaterialCount,
        List<StatItemResponse> usageTypeStats,
        List<StatItemResponse> topMaterials,
        List<StatItemResponse> topEquipment,
        List<StatItemResponse> monthlyCostStats
) {
}
