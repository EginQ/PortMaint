package com.demo.portmaint.dto;

public record UserUpdateRequest(
        Long roleId,
        String status
) {
}
