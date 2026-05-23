package com.demo.portmaint.dto;

import java.time.LocalDateTime;

public record InspectionItemResponse(
        Long id,
        Long equipId,
        String equipmentName,
        Long inspectorId,
        String inspectorName,
        String result,
        String remark,
        LocalDateTime inspectionTime
) {
}
