package com.drive.drive.permission;

import com.drive.drive.common.exception.ForbiddenException;
import com.drive.drive.common.exception.NotFoundException;
import com.drive.drive.item.ItemEntity;
import com.drive.drive.item.ItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The one place that answers "what may this user do on this item?". Rules:
 * - the owner of an item owns its whole tree (everything created inside it belongs to the same owner)
 * - a permission given on a folder also counts for everything inside it, and the highest one wins
 * - an item in the trash, or inside a folder in the trash, is invisible (NONE) for normal operations
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccessService {

    private final ItemRepository itemRepository;
    private final ItemPermissionRepository permissionRepository;

    // the item, if this user may do `needed` on it. 404 if they can't see it at all (a stranger learns nothing),
    // 403 if they can see it but their role is too low
    public ItemEntity require(Long userId, Long itemId, Access needed) {
        ItemEntity item = itemRepository.findById(itemId)
                .orElseThrow(() -> new NotFoundException("Item not found"));
        require(userId, item, needed);
        return item;
    }

    public void require(Long userId, ItemEntity item, Access needed) {
        Access access = accessOf(userId, item);
        if (access == Access.NONE) {
            throw new NotFoundException("Item not found");
        }
        if (!access.atLeast(needed)) {
            throw new ForbiddenException("You need " + needed + " access for this, you have " + access);
        }
    }

    public Access accessOf(Long userId, ItemEntity item) {
        return chainAccess(userId, item).get(0);
    }

    // the access on the item (index 0), on its parent (index 1), ... up to the root item
    public List<Access> chainAccess(Long userId, ItemEntity item) {
        List<ItemEntity> chain = new ArrayList<>();
        for (ItemEntity i = item; i != null; i = i.getParent()) {
            chain.add(i);
        }

        boolean owner = item.getOwner().getId().equals(userId);
        Map<Long, AccessRole> roles = new HashMap<>();
        if (!owner) {
            List<Long> ids = chain.stream().map(ItemEntity::getId).toList();
            permissionRepository.findValid(userId, ids, Instant.now())
                    .forEach(p -> roles.put(p.getItem().getId(), p.getRole()));
        }

        // walk from the root down: access only grows going down, and the trash hides everything below it
        Access[] result = new Access[chain.size()];
        Access inherited = Access.NONE;
        boolean trashed = false;
        for (int k = chain.size() - 1; k >= 0; k--) {
            ItemEntity i = chain.get(k);
            if (i.getTrashedAt() != null) {
                trashed = true;
            }
            AccessRole role = roles.get(i.getId());
            if (role != null) {
                inherited = Access.max(inherited, Access.from(role));
            }
            result[k] = trashed ? Access.NONE : owner ? Access.OWNER : inherited;
        }
        return List.of(result);
    }

    // true if the item or one of its parents is in the trash
    public boolean isInTrash(ItemEntity item) {
        for (ItemEntity i = item; i != null; i = i.getParent()) {
            if (i.getTrashedAt() != null) {
                return true;
            }
        }
        return false;
    }
}
