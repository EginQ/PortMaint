package com.demo.portmaint.dto;

import java.util.List;

public record PurchasePlanCreateRequest(
        Long equipId,
        String title,
        List<PurchasePlanCreateItemRequest> items
) {
}
