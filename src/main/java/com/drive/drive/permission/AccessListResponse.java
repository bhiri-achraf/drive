package com.drive.drive.permission;

import com.drive.drive.user.UserSummary;

import java.util.List;

// the "Share" dialog: the owner, and the people given access directly on this item
public record AccessListResponse(UserSummary owner, List<PermissionResponse> people) {
}
