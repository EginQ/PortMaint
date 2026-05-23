package com.demo.portmaint.dto;

import java.time.LocalDateTime;
import java.util.List;

public record PurchasePlanItemResponse(
        Long id,
        String planNo,
        Long equipmentId,
        String equipmentName,
        String title,
        String planStatus,
        Long creatorId,
        String creatorName,
        Long reviewUserId,
        String reviewUserName,
        String reviewResult,
        LocalDateTime reviewTime,
        LocalDateTime createTime,
        Integer itemCount,
        String itemSummary,
        List<PurchasePlanItemDetailResponse> items
) {
}
