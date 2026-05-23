package com.demo.portmaint.dto;

public record PlanReviewRequest(
        String reviewResult,
        String reviewComment,
        String reviewRemark,
        String planStatus
){}
