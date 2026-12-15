package com.drive.drive.user;

import java.time.Instant;

// never put passwordHash in a response
public record UserResponse(
        Long id,
        String email,
        String fullName,
        String avatarUrl,
        UserRole role,
        Instant emailVerifiedAt,
        long storageQuotaBytes,
        long storageUsedBytes,
        Instant createdAt
) {
    public static UserResponse from(UserEntity user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getAvatarUrl(),
                user.getRole(),
                user.getEmailVerifiedAt(),
                user.getStorageQuotaBytes(),
                user.getStorageUsedBytes(),
                user.getCreatedAt()
        );
    }
}
