package com.drive.drive.file;

import com.drive.drive.activity.ActivityEventEntity;
import com.drive.drive.activity.ActivityService;
import com.drive.drive.activity.ActivityType;
import com.drive.drive.common.exception.NotFoundException;
import com.drive.drive.common.exception.PayloadTooLargeException;
import com.drive.drive.common.web.PageResponse;
import com.drive.drive.common.web.Paging;
import com.drive.drive.extraction.ExtractionService;
import com.drive.drive.item.ItemEntity;
import com.drive.drive.item.ItemNames;
import com.drive.drive.item.ItemRepository;
import com.drive.drive.item.ItemResponse;
import com.drive.drive.item.ItemService;
import com.drive.drive.item.ItemType;
import com.drive.drive.item.state.ItemStateService;
import com.drive.drive.permission.Access;
import com.drive.drive.permission.AccessService;
import com.drive.drive.storage.StoredObjectEntity;
import com.drive.drive.storage.StoredObjectService;
import com.drive.drive.user.UserEntity;
import com.drive.drive.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Files = an item (name, place) + versions (each one points to stored bytes).
 * Upload v1 -> item + version 1. New upload -> version 2, the item now points to it. Old versions stay.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FileService {

    private final ItemRepository itemRepository;
    private final FileVersionRepository versionRepository;
    private final UserRepository userRepository;
    private final StoredObjectService storedObjectService;
    private final AccessService accessService;
    private final ActivityService activityService;
    private final ItemService itemService;
    private final ItemStateService itemStateService;
    private final ExtractionService extractionService;

    @Transactional
    public ItemResponse upload(Long userId, Long parentId, MultipartFile file) {
        String name = ItemNames.fromUpload(file.getOriginalFilename());

        ItemEntity parent = null;
        if (parentId != null) {
            parent = ItemService.requireFolder(accessService.require(userId, parentId, Access.EDITOR));
        }
        // the owner of the folder owns (and pays for) the file, even when someone else uploads it
        UserEntity owner = parent == null ? userRepository.getReferenceById(userId) : parent.getOwner();
        itemService.requireFreeName(owner.getId(), parent, name);

        reserveQuota(owner.getId(), file.getSize());
        StoredObjectEntity stored = store(file);

        ItemEntity item = new ItemEntity();
        item.setType(ItemType.FILE);
        item.setName(name);
        item.setParent(parent);
        item.setOwner(owner);
        item.setCreatedBy(userRepository.getReferenceById(userId));
        itemRepository.save(item);
        createVersion(item, stored, userId, null);

        ActivityEventEntity event = activityService.record(userId, item, ActivityType.ITEM_CREATED, Map.of("type", "FILE"));
        activityService.notifyOwner(event, item);
        extractionService.scheduleIfSupported(stored, userId);
        return ItemResponse.from(item);
    }

    @Transactional
    public VersionResponse addVersion(Long userId, Long itemId, MultipartFile file, String changeNote) {
        ItemEntity item = ItemService.requireFile(accessService.require(userId, itemId, Access.EDITOR));
        reserveQuota(item.getOwner().getId(), file.getSize());
        StoredObjectEntity stored = store(file);

        FileVersionEntity version = createVersion(item, stored, userId, changeNote);
        ActivityEventEntity event = activityService.record(userId, item, ActivityType.VERSION_ADDED,
                Map.of("versionNumber", version.getVersionNumber()));
        activityService.notifyOwner(event, item);
        extractionService.scheduleIfSupported(stored, userId);
        return VersionResponse.from(version);
    }

    public PageResponse<VersionResponse> listVersions(Long userId, Long itemId, int page, int size) {
        ItemService.requireFile(accessService.require(userId, itemId, Access.VIEWER));
        return PageResponse.from(versionRepository
                .findByItemId(itemId, Paging.of(page, size, null, Map.of(),
                        Sort.by(Sort.Direction.DESC, "versionNumber")))
                .map(VersionResponse::from));
    }

    // restoring never deletes history: the old content becomes a NEW version on top
    @Transactional
    public VersionResponse restoreVersion(Long userId, Long itemId, Long versionId) {
        ItemEntity item = ItemService.requireFile(accessService.require(userId, itemId, Access.EDITOR));
        FileVersionEntity old = versionRepository.findByIdAndItemId(versionId, itemId)
                .orElseThrow(() -> new NotFoundException("Version not found"));
        if (old.getId().equals(item.getCurrentVersion().getId())) {
            return VersionResponse.from(old); // already the current one
        }

        // the bytes are reused (no copy on disk), but each version counts in the quota, like an upload
        reserveQuota(item.getOwner().getId(), old.getStoredObject().getSizeBytes());
        FileVersionEntity version = createVersion(item, old.getStoredObject(), userId,
                "Restored from version " + old.getVersionNumber());

        Map<String, Object> details = new HashMap<>();
        details.put("versionNumber", version.getVersionNumber());
        details.put("restoredFrom", old.getVersionNumber());
        ActivityEventEntity event = activityService.record(userId, item, ActivityType.VERSION_ADDED, details);
        activityService.notifyOwner(event, item);
        return VersionResponse.from(version);
    }

    // versionId null = the current version
    @Transactional // writes "last opened"
    public DownloadedFile download(Long userId, Long itemId, Long versionId) {
        ItemEntity item = ItemService.requireFile(accessService.require(userId, itemId, Access.VIEWER));
        FileVersionEntity version = versionId == null
                ? item.getCurrentVersion()
                : versionRepository.findByIdAndItemId(versionId, itemId)
                .orElseThrow(() -> new NotFoundException("Version not found"));
        itemStateService.touchOpened(userId, item);
        return open(item, version);
    }

    // used by share links too, where nobody is logged in
    public DownloadedFile open(ItemEntity item, FileVersionEntity version) {
        StoredObjectEntity object = version.getStoredObject();
        return new DownloadedFile(item.getName(), object.getMimeType(), object.getSizeBytes(),
                storedObjectService.open(object));
    }

    // the next number, and the item points to it. Changing the item bumps its @Version:
    // two versions added at the same moment can't both win, one gets a 409
    @Transactional
    public FileVersionEntity createVersion(ItemEntity item, StoredObjectEntity stored, Long userId, String changeNote) {
        FileVersionEntity version = new FileVersionEntity();
        version.setItem(item);
        version.setStoredObject(stored);
        version.setVersionNumber(versionRepository.maxVersionNumber(item.getId()) + 1);
        version.setChangeNote(changeNote == null || changeNote.isBlank() ? null : changeNote.trim());
        version.setCreatedBy(userRepository.getReferenceById(userId));
        versionRepository.save(version);

        item.setCurrentVersion(version);
        itemRepository.flush();
        return version;
    }

    @Transactional
    public void reserveQuota(Long ownerId, long bytes) {
        if (userRepository.reserveBytes(ownerId, bytes) == 0) {
            throw new PayloadTooLargeException("Not enough storage left for this file");
        }
    }

    private StoredObjectEntity store(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return storedObjectService.store(in, file.getContentType());
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the upload", e);
        }
    }
}
