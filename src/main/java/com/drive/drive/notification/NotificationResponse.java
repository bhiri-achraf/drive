package com.drive.drive.notification;

import com.drive.drive.activity.ActivityResponse;

import java.time.Instant;

public record NotificationResponse(
        Long id,
        ActivityResponse activity,
        Long invitationId,   // set for an invitation: the client shows "Accept / Decline"
        Instant readAt,
        Instant createdAt
) {
    public static NotificationResponse from(NotificationEntity n) {
        return new NotificationResponse(n.getId(), ActivityResponse.from(n.getActivityEvent()),
                n.getInvitation() == null ? null : n.getInvitation().getId(),
                n.getReadAt(), n.getCreatedAt());
    }
}
