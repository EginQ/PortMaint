package com.demo.portmaint.dto;

public record DefectReviewRequest(
        String reviewResult,
        String reviewComment,
        String reviewRemark,
        String status
){}