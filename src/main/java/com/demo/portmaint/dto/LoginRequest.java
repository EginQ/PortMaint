package com.demo.portmaint.dto;

public record LoginRequest(
        String username,
        String password
) {
}
