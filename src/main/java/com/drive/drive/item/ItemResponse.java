package com.drive.drive.item;

import java.time.Instant;

public record ItemResponse(
        Long id,
        Long parentId,   // Long, not long: null means "at the root"
        ItemType type,
        String name,
        Instant createdAt,
        Instant updatedAt
) {
    public static ItemResponse from(ItemEntity entity) {
        return new ItemResponse(
                entity.getId(),
                idOf(entity.getParent()),
                entity.getType(),
                entity.getName(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    // a root item has no parent
    private static Long idOf(ItemEntity parent) {
        return parent == null ? null : parent.getId();
    }
}
