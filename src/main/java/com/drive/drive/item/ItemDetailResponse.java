package com.drive.drive.item;

import com.drive.drive.permission.Access;

import java.util.List;

// the item, the folders above it from the top down (only the ones this user can see),
// and what this user may do on it, so the client knows which buttons to show
public record ItemDetailResponse(ItemResponse item, List<PathEntry> path, Access access) {
}
