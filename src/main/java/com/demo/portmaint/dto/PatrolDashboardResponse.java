package com.demo.portmaint.dto;

import java.util.List;

public record PatrolDashboardResponse(
        long todayInspectionCount,
        long abnormalCount,
        long pendingReviewCount,
        List<EquipmentItemResponse> equipmentList,
        List<DefectItemResponse> recentDefects
) {
}
