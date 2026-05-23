package com.demo.portmaint.dto;

import java.time.LocalDateTime;

public record DefectItemResponse(
        Long id,
        Long equipId,
        String equipmentName,
        Long inspectionId,
        String defectDesc,
        String severity,
        String imageUrl,
        String status,
        Long patrolUserId,
        Long reviewUserId,
        String reviewResult,
        Long repairUserId,
        LocalDateTime reportTime,
        LocalDateTime finishTime
) {
}
