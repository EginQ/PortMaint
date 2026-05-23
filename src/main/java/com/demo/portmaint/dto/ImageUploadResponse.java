package com.demo.portmaint.dto;

public record ImageUploadResponse(
        String fileName,
        String imageUrl
) {
}
