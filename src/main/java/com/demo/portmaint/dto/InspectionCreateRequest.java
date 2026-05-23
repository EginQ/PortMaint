package com.demo.portmaint.dto;

public record InspectionCreateRequest(
        Long equipId,
        String result,
        String remark
) {
}
