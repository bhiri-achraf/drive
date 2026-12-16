package com.drive.drive.item;

import com.drive.drive.activity.ActivityEventEntity;
import com.drive.drive.activity.ActivityService;
import com.drive.drive.activity.ActivityType;
import com.drive.drive.common.exception.ConflictException;
import com.drive.drive.common.exception.ForbiddenException;
import com.drive.drive.common.web.PageResponse;
import com.drive.drive.common.web.Paging;
import com.drive.drive.item.state.ItemStateService;
import com.drive.drive.permission.Access;
import com.drive.drive.permission.AccessService;
import com.drive.drive.user.UserEntity;
import com.drive.drive.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ItemService {

    private static final Map<String, String> ITEM_SORTS = Map.of(
            "name", "name",
            "updatedAt", "updatedAt"
    );
    // folders first ("FOLDER" > "FILE" alphabetically, so DESC), then by name
    private static final Sort FOLDERS_FIRST = Sort.by(Sort.Direction.DESC, "type").and(Sort.by("name"));

    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final AccessService accessService;
    private final ActivityService activityService;
    private final ItemStateService itemStateService;

    public PageResponse<ItemResponse> list(Long userId, Long parentId, int page, int size, String sort) {
        // a folder was asked for: I must be able to see it (mine, or shared with me)
        if (parentId != null) {
            requireFolder(accessService.require(userId, parentId, Access.VIEWER));
        }
        Pageable pageable = Paging.of(page, size, sort, ITEM_SORTS, FOLDERS_FIRST);
        Page<ItemEntity> items = parentId == null
                ? itemRepository.findByOwnerIdAndParentIsNullAndTrashedAtIsNull(userId, pageable)
                : itemRepository.findByParentIdAndTrashedAtIsNull(parentId, pageable);
        return PageResponse.from(items.map(ItemResponse::from));
    }

    @Transactional // writes "last opened", for the Recent page
    public ItemDetailResponse findById(Long userId, Long itemId) {
        ItemEntity item = accessService.require(userId, itemId, Access.VIEWER);

        // the access on the item, its parent, its grand-parent... (index 0 = the item)
        List<Access> chain = accessService.chainAccess(userId, item);

        // walk up the parents, but stop where this user's access stops:
        // someone I shared "2026" with must not learn that it sits in "Work"
        List<PathEntry> path = new ArrayList<>();
        int level = 1;
        for (ItemEntity f = item.getParent(); f != null && chain.get(level) != Access.NONE; f = f.getParent(), level++) {
            path.add(PathEntry.from(f));
        }
        Collections.reverse(path); // collected bottom-up, a breadcrumb reads top-down

        itemStateService.touchOpened(userId, item);
        return new ItemDetailResponse(ItemResponse.from(item), path, chain.get(0));
    }

    @Transactional
    public ItemResponse createFolder(Long userId, FolderRequest request) {
        String name = ItemNames.clean(request.name());

        // where: null = root of My Drive, otherwise a folder I can edit (mine or shared with me)
        ItemEntity parent = null;
        if (request.parentId() != null) {
            parent = requireFolder(accessService.require(userId, request.parentId(), Access.EDITOR));
        }

        // a tree has one owner: a folder created in Sara's folder belongs to Sara
        UserEntity owner = parent == null ? userRepository.getReferenceById(userId) : parent.getOwner();
        requireFreeName(owner.getId(), parent, name);

        ItemEntity folder = new ItemEntity();
        folder.setType(ItemType.FOLDER);
        folder.setName(name);
        folder.setParent(parent);
        folder.setOwner(owner);
        folder.setCreatedBy(userRepository.getReferenceById(userId));
        itemRepository.save(folder);

        ActivityEventEntity event = activityService.record(userId, folder, ActivityType.ITEM_CREATED, Map.of("type", "FOLDER"));
        activityService.notifyOwner(event, folder);
        return ItemResponse.from(folder);
    }

    @Transactional
    public ItemResponse rename(Long userId, Long itemId, RenameRequest request) {
        String name = ItemNames.clean(request.name());
        ItemEntity item = accessService.require(userId, itemId, Access.EDITOR);

        String oldName = item.getName();
        if (oldName.equals(name)) {
            return ItemResponse.from(item);
        }
        // "Report.pdf" -> "report.pdf" is the same item: no need to look for a duplicate
        if (!oldName.equalsIgnoreCase(name)) {
            requireFreeName(item.getOwner().getId(), item.getParent(), name); // NEXT TO the item: in its parent
        }
        item.setName(name);
        itemRepository.flush(); // write now, so updatedAt in the response is the new one

        ActivityEventEntity event = activityService.record(userId, item, ActivityType.ITEM_RENAMED,
                Map.of("oldName", oldName, "newName", name));
        activityService.notifyOwner(event, item);
        return ItemResponse.from(item);
    }

    @Transactional
    public ItemResponse move(Long userId, Long itemId, MoveRequest request) {
        ItemEntity item = accessService.require(userId, itemId, Access.EDITOR);

        // already there? nothing to do (and the name check would find the item itself)
        Long fromParentId = item.getParent() == null ? null : item.getParent().getId();
        if (Objects.equals(fromParentId, request.parentId())) {
            return ItemResponse.from(item);
        }

        ItemEntity destination = null;
        if (request.parentId() == null) {
            // the root is the owner's own place
            if (!accessService.accessOf(userId, item).atLeast(Access.OWNER)) {
                throw new ForbiddenException("Only the owner can move an item to the root of their drive");
            }
        } else {
            destination = requireFolder(accessService.require(userId, request.parentId(), Access.EDITOR));
            // a tree has one owner: moving into another person's drive would change who owns (and pays for) it
            if (!destination.getOwner().getId().equals(item.getOwner().getId())) {
                throw new ConflictException("Items can only be moved inside the same owner's drive");
            }
            // walk up from the destination: if we meet the item, it would end up inside itself
            for (ItemEntity f = destination; f != null; f = f.getParent()) {
                if (f.getId().equals(item.getId())) {
                    throw new ConflictException("A folder can't be moved inside itself");
                }
            }
        }

        requireFreeName(item.getOwner().getId(), destination, item.getName());
        item.setParent(destination);
        itemRepository.flush();

        Map<String, Object> details = new HashMap<>(); // HashMap: Map.of refuses null (the root)
        details.put("fromParentId", fromParentId);
        details.put("toParentId", request.parentId());
        ActivityEventEntity event = activityService.record(userId, item, ActivityType.ITEM_MOVED, details);
        activityService.notifyOwner(event, item);
        return ItemResponse.from(item);
    }

    // ---- rules shared with files and the trash ----

    // no two items with the same name in the same place (the database index says the same, this gives a clear message)
    public void requireFreeName(Long ownerId, ItemEntity parent, String name) {
        boolean taken = parent == null
                ? itemRepository.existsByOwnerIdAndParentIsNullAndNameIgnoreCaseAndTrashedAtIsNull(ownerId, name)
                : itemRepository.existsByParentIdAndNameIgnoreCaseAndTrashedAtIsNull(parent.getId(), name);
        if (taken) {
            throw new ConflictException("A file or folder named '" + name + "' already exists here");
        }
    }

    public static ItemEntity requireFolder(ItemEntity item) {
        if (item.getType() != ItemType.FOLDER) {
            throw new ConflictException("This item is not a folder");
        }
        return item;
    }

    public static ItemEntity requireFile(ItemEntity item) {
        if (item.getType() != ItemType.FILE) {
            throw new ConflictException("This item is not a file");
        }
        return item;
    }
}
