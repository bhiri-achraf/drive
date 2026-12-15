package com.drive.drive.auth;

import java.time.Instant;

// one logged-in device, for the "my devices" page
public record SessionResponse(
        Long id,
        String userAgent,
        String ip,
        Instant createdAt,
        Instant lastUsedAt
) {
    public static SessionResponse from(RefreshTokenEntity row) {
        return new SessionResponse(
                row.getId(),
                row.getUserAgent(),
                row.getIp(),
                row.getCreatedAt(),
                row.getUpdatedAt() // changes at every refresh
        );
    }
}
