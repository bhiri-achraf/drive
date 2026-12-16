package com.drive.drive.item.trash;

import com.drive.drive.activity.ActivityEventEntity;
import com.drive.drive.activity.ActivityService;
import com.drive.drive.activity.ActivityType;
import com.drive.drive.common.exception.NotFoundException;
import com.drive.drive.common.web.PageResponse;
import com.drive.drive.common.web.Paging;
import com.drive.drive.item.ItemEntity;
import com.drive.drive.item.ItemRepository;
import com.drive.drive.item.ItemResponse;
import com.drive.drive.item.ItemService;
import com.drive.drive.permission.Access;
import com.drive.drive.permission.AccessService;
import com.drive.drive.storage.StoredObjectService;
import com.drive.drive.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Trash in two steps, like every drive:
 * 1. trash: only trashed_at is set, on the item itself. Everything inside a trashed folder becomes invisible
 *    (AccessService checks the parents), and comes back with it on restore.
 * 2. delete forever: the rows and the bytes really go, and the owner gets the space back.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TrashService {

    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final AccessService accessService;
    private final ActivityService activityService;
    private final ItemService itemService;
    private final StoredObjectService storedObjectService;

    @Transactional
    public void trash(Long userId, Long itemId) {
        ItemEntity item = accessService.require(userId, itemId, Access.EDITOR);
        item.setTrashedAt(Instant.now());
        item.setTrashedBy(userRepository.getReferenceById(userId));

        ActivityEventEntity event = activityService.record(userId, item, ActivityType.ITEM_TRASHED, null);
        activityService.notifyOwner(event, item);
    }

    public PageResponse<ItemResponse> list(Long userId, int page, int size) {
        return PageResponse.from(itemRepository
                .findByOwnerIdAndTrashedAtIsNotNull(userId,
                        Paging.of(page, size, null, Map.of(), Sort.by(Sort.Direction.DESC, "trashedAt")))
                .map(ItemResponse::from));
    }

    @Transactional
    public ItemResponse restore(Long userId, Long itemId) {
        ItemEntity item = myTrashedItem(userId, itemId);

        // if its folder is in the trash too, put it back at the root rather than somewhere invisible
        ItemEntity parent = item.getParent();
        boolean toRoot = parent != null && accessService.isInTrash(parent);
        if (toRoot) {
            parent = null;
        }
        // while it was in the trash, another item may have taken its name
        itemService.requireFreeName(userId, parent, item.getName());

        item.setTrashedAt(null);
        item.setTrashedBy(null);
        item.setParent(parent);
        itemRepository.flush();

        activityService.record(userId, item, ActivityType.ITEM_RESTORED, Map.of("toRoot", toRoot));
        return ItemResponse.from(item);
    }

    @Transactional
    public void deleteForever(Long userId, Long itemId) {
        ItemEntity item = myTrashedItem(userId, itemId);
        String name = item.getName();

        // measure before deleting: afterwards the rows are gone
        long bytes = itemRepository.sumVersionBytes(itemId);
        List<Long> storedObjectIds = itemRepository.storedObjectIdsInTree(itemId);

        itemRepository.clearCurrentVersionsInTree(itemId);
        itemRepository.deleteTree(itemId);

        userRepository.releaseBytes(userId, bytes);
        storedObjectService.deleteUnused(storedObjectIds);
        activityService.recordWithoutItem(userId, name, ActivityType.ITEM_DELETED,
                Map.of("itemId", itemId, "freedBytes", bytes));
    }

    @Transactional
    public void empty(Long userId) {
        List<Long> ids = itemRepository.findByOwnerIdAndTrashedAtIsNotNull(userId).stream()
                .map(ItemEntity::getId).toList();
        ids.forEach(id -> deleteForever(userId, id));
    }

    // only the owner restores or deletes, and only what is in the trash
    private ItemEntity myTrashedItem(Long userId, Long itemId) {
        return itemRepository.findById(itemId)
                .filter(i -> i.getOwner().getId().equals(userId))
                .filter(i -> i.getTrashedAt() != null)
                .orElseThrow(() -> new NotFoundException("Item not found in your trash"));
    }
}
