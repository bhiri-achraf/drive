package com.drive.drive.item;

import com.drive.drive.storage.StoredObjectEntity;
import com.drive.drive.version.FileVersionEntity;

import java.time.Instant;

public record ItemResponse(
        Long id,
        Long parentId,         // Long, not long: null means "at the root"
        Long ownerId,
        ItemType type,
        String name,
        Long sizeBytes,        // files only: size of the current version
        String mimeType,       // files only
        Integer versionNumber, // files only
        Instant createdAt,
        Instant updatedAt
) {
    public static ItemResponse from(ItemEntity entity) {
        FileVersionEntity version = entity.getCurrentVersion();
        StoredObjectEntity object = version == null ? null : version.getStoredObject();
        return new ItemResponse(
                entity.getId(),
                idOf(entity.getParent()),
                entity.getOwner().getId(),
                entity.getType(),
                entity.getName(),
                object == null ? null : object.getSizeBytes(),
                object == null ? null : object.getMimeType(),
                version == null ? null : version.getVersionNumber(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    // a root item has no parent
    private static Long idOf(ItemEntity parent) {
        return parent == null ? null : parent.getId();
    }
}
