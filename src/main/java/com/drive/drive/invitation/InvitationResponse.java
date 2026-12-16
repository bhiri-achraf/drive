package com.drive.drive.invitation;

import com.drive.drive.item.ItemType;
import com.drive.drive.permission.AccessRole;
import com.drive.drive.user.UserSummary;

import java.time.Instant;

public record InvitationResponse(
        Long id,
        Long itemId,
        String itemName,
        ItemType itemType,
        String email,
        AccessRole role,
        InvitationStatus status,
        UserSummary invitedBy,
        Instant expiresAt,
        Instant createdAt
) {
    public static InvitationResponse from(InvitationEntity i) {
        return new InvitationResponse(i.getId(), i.getItem().getId(), i.getItem().getName(), i.getItem().getType(),
                i.getEmail(), i.getRole(), i.getStatus(), UserSummary.from(i.getInvitedBy()),
                i.getExpiresAt(), i.getCreatedAt());
    }
}
