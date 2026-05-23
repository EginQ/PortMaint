package com.demo.portmaint.dto;

import java.time.LocalDateTime;

public record MaintenanceRecordItemResponse(
        Long id,
        Long planId,
        Long defectId,
        Long equipId,
        String equipmentName,
        String recordType,
        LocalDateTime maintenanceTime,
        Long maintenanceUser,
        String maintenanceDesc,
        String result
) {
}
