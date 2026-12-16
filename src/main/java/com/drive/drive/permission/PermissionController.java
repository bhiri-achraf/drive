package com.drive.drive.permission;

import com.drive.drive.common.web.PageResponse;
import com.drive.drive.item.ItemResponse;
import com.drive.drive.security.CurrentUserId;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionService permissionService;

    @GetMapping("/items/{id}/permissions")
    public AccessListResponse list(@CurrentUserId Long userId, @PathVariable Long id) {
        return permissionService.list(userId, id);
    }

    @PatchMapping("/items/{id}/permissions/{targetUserId}")
    public PermissionResponse changeRole(@CurrentUserId Long userId, @PathVariable Long id,
                                         @PathVariable Long targetUserId,
                                         @Valid @RequestBody ChangeRoleRequest request) {
        return permissionService.changeRole(userId, id, targetUserId, request);
    }

    // with my own id: I leave the item
    @DeleteMapping("/items/{id}/permissions/{targetUserId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@CurrentUserId Long userId, @PathVariable Long id, @PathVariable Long targetUserId) {
        permissionService.remove(userId, id, targetUserId);
    }

    @GetMapping("/shared-with-me")
    public PageResponse<ItemResponse> sharedWithMe(@CurrentUserId Long userId,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size) {
        return permissionService.sharedWithMe(userId, page, size);
    }
}
