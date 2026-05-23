package com.demo.portmaint.dto;

import java.util.List;

public record DefectStatsResponse(
        long totalDefectCount,
        long pendingReviewCount,
        long repairingCount,
        long completedCount,
        long approvedCount,
        long rejectedCount,
        long highSeverityCount,
        double closeRate,
        double averageCloseHours,
        List<StatItemResponse> severityStats,
        List<StatItemResponse> statusStats,
        List<StatItemResponse> equipmentStats,
        List<StatItemResponse> monthlyStats
) {
}
