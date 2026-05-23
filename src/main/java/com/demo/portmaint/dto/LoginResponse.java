package com.demo.portmaint.dto;

public record LoginResponse(
        Long id,
        String username,
        String realName,
        String roleName,
        String status,
        String roleKey,
        String homePath
) {
}
