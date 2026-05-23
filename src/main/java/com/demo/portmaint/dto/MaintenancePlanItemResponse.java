package com.demo.portmaint.dto;

import java.time.LocalDate;

public record MaintenancePlanItemResponse(
        Long id,
        String planNo,
        Long equipId,
        String equipmentName,
        String planType,
        String title,
        String content,
        LocalDate startTime,
        LocalDate endTime,
        String planStatus,
        Integer maintainCycleWeeks,
        Long creatorId,
        Long reviewUserId,
        String reviewResult
) {
}
