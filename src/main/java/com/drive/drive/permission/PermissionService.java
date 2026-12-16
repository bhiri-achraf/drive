package com.drive.drive.permission;

import com.drive.drive.activity.ActivityEventEntity;
import com.drive.drive.activity.ActivityService;
import com.drive.drive.activity.ActivityType;
import com.drive.drive.common.exception.ForbiddenException;
import com.drive.drive.common.exception.NotFoundException;
import com.drive.drive.common.web.PageResponse;
import com.drive.drive.common.web.Paging;
import com.drive.drive.item.ItemEntity;
import com.drive.drive.item.ItemResponse;
import com.drive.drive.user.UserSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Who has access. Access is GIVEN through an invitation (the person accepts it), and managed here:
 * see it, change a role, remove someone. Only the owner manages access; anyone can leave an item shared with them.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PermissionService {

    private final ItemPermissionRepository permissionRepository;
    private final AccessService accessService;
    private final ActivityService activityService;

    public AccessListResponse list(Long userId, Long itemId) {
        ItemEntity item = accessService.require(userId, itemId, Access.VIEWER);
        List<PermissionResponse> people = permissionRepository.findByItemIdOrderByCreatedAt(itemId).stream()
                .map(PermissionResponse::from).toList();
        return new AccessListResponse(UserSummary.from(item.getOwner()), people);
    }

    @Transactional
    public PermissionResponse changeRole(Long userId, Long itemId, Long targetUserId, ChangeRoleRequest request) {
        ItemEntity item = accessService.require(userId, itemId, Access.OWNER);
        ItemPermissionEntity permission = permissionRepository.findByItemIdAndUserId(itemId, targetUserId)
                .orElseThrow(() -> new NotFoundException("This person has no access on this item"));

        Map<String, Object> details = new HashMap<>();
        details.put("userId", targetUserId);
        details.put("oldRole", permission.getRole().name());
        details.put("newRole", request.role().name());
        permission.setRole(request.role());
        permission.setExpiresAt(request.expiresAt());

        ActivityEventEntity event = activityService.record(userId, item, ActivityType.ACCESS_CHANGED, details);
        activityService.notify(event, List.of(targetUserId));
        return PermissionResponse.from(permission);
    }

    // the owner removes someone, or a person leaves an item shared with them
    @Transactional
    public void remove(Long userId, Long itemId, Long targetUserId) {
        boolean leaving = userId.equals(targetUserId);
        ItemEntity item = accessService.require(userId, itemId, leaving ? Access.VIEWER : Access.OWNER);
        ItemPermissionEntity permission = permissionRepository.findByItemIdAndUserId(itemId, targetUserId)
                .orElseThrow(() -> new NotFoundException(leaving
                        ? "Your access comes from a parent folder: leave that folder instead"
                        : "This person has no access on this item"));
        if (item.getOwner().getId().equals(targetUserId)) {
            throw new ForbiddenException("The owner can't be removed");
        }
        permissionRepository.delete(permission);

        ActivityEventEntity event = activityService.record(userId, item, ActivityType.ACCESS_REVOKED,
                Map.of("userId", targetUserId, "left", leaving));
        activityService.notify(event, List.of(targetUserId, item.getOwner().getId()));
    }

    // "Shared with me": what others gave me directly
    public PageResponse<ItemResponse> sharedWithMe(Long userId, int page, int size) {
        Page<ItemEntity> items = permissionRepository.findSharedWith(userId, Instant.now(),
                Paging.of(page, size, null, Map.of(), Sort.by(Sort.Direction.DESC, "createdAt")));
        // hide the ones whose parent folder went to the trash
        var visible = items.getContent().stream()
                .filter(i -> accessService.accessOf(userId, i) != Access.NONE)
                .map(ItemResponse::from).toList();
        return PageResponse.from(new PageImpl<>(visible, items.getPageable(), items.getTotalElements()));
    }
}
