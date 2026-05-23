package com.demo.portmaint.dto;

import java.util.List;

public record DashboardSummaryResponse(
        long pendingPlanCount,
        long pendingDefectCount,
        long approvedThisMonthCount,
        long rejectedThisMonthCount,
        long overduePlanCount,
        long openDefectCount,
        List<MaintenancePlanItemResponse> pendingPlans,
        List<DefectItemResponse> pendingDefects
) {
}
