package com.buddy.auth.dto;

import java.util.List;

public record LoginResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        String firstName,
        String lastName,
        String email,
        List<String> roles
) {
}
