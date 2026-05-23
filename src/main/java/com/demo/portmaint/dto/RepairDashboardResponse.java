package com.demo.portmaint.dto;

import java.util.List;

public record RepairDashboardResponse(
        long waitingRepairCount,
        long approvedPlanCount,
        List<DefectItemResponse> defectTasks,
        List<MaintenancePlanItemResponse> planTasks,
        List<MaintenanceRecordItemResponse> recentRecords,
        List<EquipmentItemResponse> equipmentList,
        List<EquipmentItemResponse> overdueMaintainList,
        List<EquipmentItemResponse> dueSoonMaintainList
) {
}
