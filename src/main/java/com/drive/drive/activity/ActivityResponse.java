package com.drive.drive.activity;

import com.drive.drive.user.UserSummary;

import java.time.Instant;
import java.util.Map;

public record ActivityResponse(
        Long id,
        ActivityType type,
        UserSummary actor,   // null if that user was deleted
        Long itemId,         // null if the item was deleted forever
        String itemName,     // kept, so the history still reads well after a delete
        Map<String, Object> details,
        Instant createdAt
) {
    public static ActivityResponse from(ActivityEventEntity e) {
        return new ActivityResponse(e.getId(), e.getType(), UserSummary.from(e.getActor()),
                e.getItem() == null ? null : e.getItem().getId(),
                e.getItemName(), e.getDetails(), e.getCreatedAt());
    }
}
