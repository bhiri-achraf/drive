package com.drive.drive.permission;

import com.drive.drive.user.UserSummary;

import java.time.Instant;

public record PermissionResponse(
        UserSummary user,
        AccessRole role,
        UserSummary grantedBy,
        Instant expiresAt,
        Instant createdAt
) {
    public static PermissionResponse from(ItemPermissionEntity p) {
        return new PermissionResponse(UserSummary.from(p.getUser()), p.getRole(),
                UserSummary.from(p.getGrantedBy()), p.getExpiresAt(), p.getCreatedAt());
    }
}
