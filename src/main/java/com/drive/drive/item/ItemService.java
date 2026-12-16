package com.drive.drive.item;

import com.drive.drive.common.exception.BadRequestException;
import com.drive.drive.common.exception.ConflictException;
import com.drive.drive.common.exception.NotFoundException;
import com.drive.drive.common.web.PageResponse;
import com.drive.drive.common.web.Paging;
import com.drive.drive.user.UserEntity;
import com.drive.drive.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ItemService {

    private final ItemRepository itemRepository;
    private final UserRepository userRepository;

    public PageResponse<ItemResponse> list(Long userId,Long parentId,int page, int size, String sort){
        // a folder was asked for  : it must be mine, and not in the trash
        if(parentId !=null){
            getMyFolderOrThrow(userId,parentId);

        }
        Pageable pageable = Paging.of(page,size,sort,ITEM_SORTS,FOLDERS_FIRST);
        Page<ItemEntity> items = parentId == null ?
                itemRepository.findByOwnerIdAndParentIsNullAndTrashedAtIsNull(userId, pageable) :
                itemRepository.findByParentIdAndTrashedAtIsNull(parentId, pageable);
        return PageResponse.from(items.map(ItemResponse::from));
    }

    @Transactional
    public ItemResponse createFolder(Long userId, FolderRequest request) {
        // 1. the name
        String name = cleanName(request.name());

        // 2. where: null = root of My Drive, otherwise a folder of this user
        ItemEntity parent = null;
        if (request.parentId() != null) {
            parent = getMyFolderOrThrow(userId, request.parentId());
        }

        // 3. no two items with the same name in the same place
        checkNameIsFree(userId, parent, name);

        // 4. create it
        UserEntity user = userRepository.getReferenceById(userId);
        ItemEntity folder = new ItemEntity();
        folder.setType(ItemType.FOLDER);
        folder.setName(name);
        folder.setParent(parent);
        folder.setOwner(user);
        folder.setCreatedBy(user);
        return ItemResponse.from(itemRepository.save(folder));
    }

    @Transactional
    public ItemResponse rename(Long userId,Long itemId, RenameRequest request) {
        String name = cleanName(request.name());

        ItemEntity item =getMyItemOrThrow(userId,itemId);

        if(!item.getName().equalsIgnoreCase(name)){
            checkNameIsFree(userId,item.getParent(),name);
        }
        item.setName(name);
        itemRepository.flush();
        return ItemResponse.from(itemRepository.save(item));
    }
    @Transactional
    public ItemResponse move(Long userId, Long itemId, MoveRequest request) {
        // 1. the item to move: a file or a folder, mine, not in the trash
        ItemEntity item = getMyItemOrThrow(userId, itemId);

        // 2. already there? nothing to do
        Long currentParentId = item.getParent() == null ? null : item.getParent().getId();
        if (Objects.equals(currentParentId, request.parentId())) {
            return ItemResponse.from(item);
        }

        // 3. the destination: null = root, otherwise one of my folders
        ItemEntity destination = null;
        if (request.parentId() != null) {
            destination = getMyFolderOrThrow(userId, request.parentId());

            // 4. walk up from the destination: if we meet the item, it would end up inside itself
            for (ItemEntity f = destination; f != null; f = f.getParent()) {
                if (f.getId().equals(item.getId())) {
                    throw new ConflictException("A folder can't be moved inside itself");
                }
            }
        }

        // 5. the name must be free in the new place
        checkNameIsFree(userId, destination, item.getName());

        // 6. move it: only the parent changes
        item.setParent(destination);
        itemRepository.flush();
        return ItemResponse.from(item);
    }
    // trims the name, and refuses anything that could look like a path
    private String cleanName(String raw) {
        String name = raw == null ? "" : raw.trim();
        if (name.isEmpty() || name.equals(".") || name.equals("..")
                || name.contains("/") || name.contains("\\")) {
            throw new BadRequestException("Invalid name: it can't be empty, '.', '..', or contain / or \\");
        }
        return name;
    }

    // missing, someone else's, or in the trash: the same 404, so a stranger learns nothing
    private ItemEntity getMyFolderOrThrow(Long userId, Long folderId) {
   ItemEntity item = getMyItemOrThrow(userId, folderId);
   if(item.getType() != ItemType.FOLDER){
       throw  new ConflictException("this item is not a folder");
   }
   return item;
    }

    private void checkNameIsFree(Long userId, ItemEntity parent, String name) {
        boolean taken = parent == null
                ? itemRepository.existsByOwnerIdAndParentIsNullAndNameIgnoreCaseAndTrashedAtIsNull(userId, name)
                : itemRepository.existsByParentIdAndNameIgnoreCaseAndTrashedAtIsNull(parent.getId(), name);
        if (taken) {
            throw new ConflictException("A file or folder with this name already exists here");
        }
    }

    private static final Map<String, String> ITEM_SORTS = Map.of(
            "name", "name",
            "updatedAt", "updatedAt"
    );
    private ItemEntity getMyItemOrThrow(Long userId, Long itemId) {
        return itemRepository.findById(itemId)
                .filter(i ->i.getOwner().getId().equals(userId))
                .filter(i-> i.getTrashedAt() == null)
                .orElseThrow(()-> new NotFoundException("Item not found"));
    }

    private static final Sort FOLDERS_FIRST = Sort.by(Sort.Direction.DESC, "type").and(Sort.by("name"));

}
