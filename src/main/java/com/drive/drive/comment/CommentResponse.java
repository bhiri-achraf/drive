package com.drive.drive.comment;

import com.drive.drive.user.UserSummary;

import java.time.Instant;

// a flat list, oldest first: the client groups replies under their parentId
public record CommentResponse(
        Long id,
        Long parentId,
        UserSummary author,
        String body,
        Instant resolvedAt,
        UserSummary resolvedBy,
        Instant createdAt,
        Instant updatedAt
) {
    public static CommentResponse from(CommentEntity c) {
        return new CommentResponse(c.getId(), c.getParent() == null ? null : c.getParent().getId(),
                UserSummary.from(c.getAuthor()), c.getBody(), c.getResolvedAt(),
                UserSummary.from(c.getResolvedBy()), c.getCreatedAt(), c.getUpdatedAt());
    }
}
