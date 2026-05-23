package com.demo.portmaint.dto;

public record DefectCreateRequest(
        Long equipId,
        String defectDesc,
        String severity,
        String imageUrl
) {
}
