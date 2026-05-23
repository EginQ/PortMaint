package com.demo.portmaint.dto;

import java.time.LocalDateTime;

public record UserItemResponse(
        Long id,
        String username,
        String realName,
        String phone,
        Long roleId,
        String roleName,
        String status,
        LocalDateTime createTime
) {
}
