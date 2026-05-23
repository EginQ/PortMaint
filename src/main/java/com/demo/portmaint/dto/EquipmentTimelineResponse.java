package com.demo.portmaint.dto;

import java.util.List;

public record EquipmentTimelineResponse(
        List<MaintenancePlanItemResponse> planTasks,
        List<MaintenanceRecordItemResponse> recentRecords,
        List<DefectItemResponse> defectTasks,
        List<InspectionItemResponse> inspections
) {
}
