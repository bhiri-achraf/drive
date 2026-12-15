package com.drive.drive.auth;

public record TokenResponse(
        String accessToken, String refreshToken
) {
}
