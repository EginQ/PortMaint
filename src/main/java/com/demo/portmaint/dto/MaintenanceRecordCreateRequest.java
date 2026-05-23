package com.demo.portmaint.dto;

public record MaintenanceRecordCreateRequest(
        Long planId,
        Long defectId,
        Long equipId,
        String recordType,
        String maintenanceDesc,
        String result,
        java.util.List<MaterialConsumeRequest> materials
) {
}
