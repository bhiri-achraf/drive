package com.drive.drive.sharelink;

import com.drive.drive.permission.AccessRole;

import java.time.Instant;

// token: only in the answer to "create". After that we can't show it again, we only have its hash
public record ShareLinkResponse(
        Long id,
        String token,
        AccessRole role,
        boolean hasPassword,
        Instant expiresAt,
        Instant revokedAt,
        boolean active,
        Instant createdAt
) {
    public static ShareLinkResponse from(ShareLinkEntity link, String token) {
        boolean active = link.getRevokedAt() == null
                && (link.getExpiresAt() == null || link.getExpiresAt().isAfter(Instant.now()));
        return new ShareLinkResponse(link.getId(), token, link.getRole(), link.getPasswordHash() != null,
                link.getExpiresAt(), link.getRevokedAt(), active, link.getCreatedAt());
    }
}
