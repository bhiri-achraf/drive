package com.drive.drive.version;

import com.drive.drive.user.UserSummary;

import java.time.Instant;

public record VersionResponse(
        Long id,
        int versionNumber,
        long sizeBytes,
        String mimeType,
        String changeNote,
        UserSummary createdBy,
        boolean current,
        Instant createdAt
) {
    public static VersionResponse from(FileVersionEntity v) {
        var current = v.getItem().getCurrentVersion();
        return new VersionResponse(v.getId(), v.getVersionNumber(),
                v.getStoredObject().getSizeBytes(), v.getStoredObject().getMimeType(),
                v.getChangeNote(), UserSummary.from(v.getCreatedBy()),
                current != null && current.getId().equals(v.getId()),
                v.getCreatedAt());
    }
}
