package com.demo.portmaint.dto;

import java.util.List;

public record MaintenanceStatsResponse(
        long totalPlanCount,
        long approvedPlanCount,
        long completedPlanCount,
        long totalRecordCount,
        long completedRecordCount,
        long overdueEquipmentCount,
        long dueSoonEquipmentCount,
        double planCompletionRate,
        double recordCompletionRate,
        List<StatItemResponse> planStatusStats,
        List<StatItemResponse> planTypeStats,
        List<StatItemResponse> equipmentStats,
        List<StatItemResponse> monthlyStats
) {
}
