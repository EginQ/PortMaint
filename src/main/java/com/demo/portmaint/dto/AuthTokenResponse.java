package com.demo.portmaint.dto;

public record AuthTokenResponse(
        String tokenType,
        String accessToken,
        long expiresIn,
        LoginResponse user
) {
}
