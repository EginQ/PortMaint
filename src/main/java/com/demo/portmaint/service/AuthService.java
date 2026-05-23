package com.demo.portmaint.service;

import com.demo.portmaint.dto.AuthTokenResponse;
import com.demo.portmaint.dto.LoginRequest;
import com.demo.portmaint.dto.LoginResponse;
import com.demo.portmaint.model.UserAccount;
import com.demo.portmaint.repository.UserAccountRepository;
import com.demo.portmaint.util.JwtTokenProvider;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserAccountRepository userAccountRepository;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(UserAccountRepository userAccountRepository,
                       JwtTokenProvider jwtTokenProvider) {
        this.userAccountRepository = userAccountRepository;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    public AuthTokenResponse login(LoginRequest request) {
        if (request.username() == null || request.username().isBlank()
                || request.password() == null || request.password().isBlank()) {
            throw new IllegalArgumentException("username and password are required");
        }

        UserAccount user = userAccountRepository.findByUsername(request.username())
                .orElseThrow(() -> new IllegalArgumentException("username not found"));

        if (!"ENABLED".equalsIgnoreCase(user.getStatus())) {
            throw new IllegalArgumentException("user is disabled");
        }

        if (!request.password().equals(user.getPassword())) {
            throw new IllegalArgumentException("password is incorrect");
        }

        return new AuthTokenResponse(
                "Bearer",
                jwtTokenProvider.generateToken(user.getUsername()),
                jwtTokenProvider.getExpirationSeconds(),
                toResponse(user)
        );
    }

    public void logout() {
    }

    public LoginResponse currentUser(Authentication authentication) {
        if (authentication == null || authentication.getName() == null || authentication.getName().isBlank()) {
            throw new IllegalArgumentException("user not authenticated");
        }

        UserAccount user = userAccountRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("user not found"));

        return toResponse(user);
    }

    private LoginResponse toResponse(UserAccount user) {
        String roleKey = resolveRoleKey(user.getRole() == null ? null : user.getRole().getRoleName());
        return new LoginResponse(
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                user.getRole() == null ? null : user.getRole().getRoleName(),
                user.getStatus(),
                roleKey,
                resolveHomePath(roleKey)
        );
    }

    private String resolveRoleKey(String roleName) {
        if (roleName == null || roleName.isBlank()) {
            return "default";
        }

        String normalized = roleName.trim().toLowerCase();
        if (normalized.contains("repair") || normalized.contains("维修")) {
            return "repair";
        }
        if (normalized.contains("patrol") || normalized.contains("巡检")) {
            return "patrol";
        }
        return "default";
    }

    private String resolveHomePath(String roleKey) {
        return switch (roleKey) {
            case "patrol" -> "/pages/patrol/home/index";
            case "repair" -> "/pages/repair/home/index";
            default -> "/pages/index/index";
        };
    }
}
