package com.drive.drive.draft;

import com.drive.drive.user.UserSummary;

import java.time.Instant;

public record DraftResponse(
        Long id,
        Long itemId,
        DraftStatus status,
        UserSummary startedBy,
        Integer baseVersionNumber,      // the version the draft started from
        Integer publishedVersionNumber, // set once PUBLISHED
        String content,
        int lockVersion,                // send it back when saving
        Instant createdAt,
        Instant updatedAt
) {
    public static DraftResponse from(DraftEntity d) {
        return new DraftResponse(d.getId(), d.getItem().getId(), d.getStatus(), UserSummary.from(d.getStartedBy()),
                d.getBaseVersion() == null ? null : d.getBaseVersion().getVersionNumber(),
                d.getPublishedVersion() == null ? null : d.getPublishedVersion().getVersionNumber(),
                d.getContent(), d.getLockVersion(), d.getCreatedAt(), d.getUpdatedAt());
    }
}
