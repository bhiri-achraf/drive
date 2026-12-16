package com.drive.drive.draft;

import com.drive.drive.activity.ActivityEventEntity;
import com.drive.drive.activity.ActivityService;
import com.drive.drive.activity.ActivityType;
import com.drive.drive.common.exception.ConflictException;
import com.drive.drive.common.exception.NotFoundException;
import com.drive.drive.extraction.ExtractionService;
import com.drive.drive.item.ItemEntity;
import com.drive.drive.item.ItemService;
import com.drive.drive.permission.Access;
import com.drive.drive.permission.AccessService;
import com.drive.drive.storage.StoredObjectEntity;
import com.drive.drive.storage.StoredObjectService;
import com.drive.drive.user.UserRepository;
import com.drive.drive.version.FileService;
import com.drive.drive.version.FileVersionEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;

/**
 * A shared draft: editors change the text of a file together, without making a new version at each save.
 * - one OPEN draft per file, everyone who can edit works on the same one
 * - each save sends the lockVersion it loaded: if someone saved in between, 409 instead of erasing their work
 * - publish = the draft's text becomes a new version of the file
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DraftService {

    private static final long MAX_TEXT_BYTES = 1_000_000;

    private final DraftRepository draftRepository;
    private final UserRepository userRepository;
    private final AccessService accessService;
    private final ActivityService activityService;
    private final StoredObjectService storedObjectService;
    private final FileService fileService;
    private final ExtractionService extractionService;

    // open the file's draft, or start one from the current version's text
    @Transactional
    public DraftResponse open(Long userId, Long itemId) {
        ItemEntity item = ItemService.requireFile(accessService.require(userId, itemId, Access.EDITOR));
        var existing = draftRepository.findByItemIdAndStatus(itemId, DraftStatus.OPEN);
        if (existing.isPresent()) {
            return DraftResponse.from(existing.get());
        }

        FileVersionEntity base = item.getCurrentVersion();
        DraftEntity draft = new DraftEntity();
        draft.setItem(item);
        draft.setStartedBy(userRepository.getReferenceById(userId));
        draft.setBaseVersion(base);
        draft.setContent(textOf(base.getStoredObject()));
        draftRepository.saveAndFlush(draft);

        ActivityEventEntity event = activityService.record(userId, item, ActivityType.DRAFT_STARTED,
                Map.of("draftId", draft.getId()));
        activityService.notifyOwner(event, item);
        return DraftResponse.from(draft);
    }

    // who is editing what: anyone who can see the file can see its draft
    public DraftResponse current(Long userId, Long itemId) {
        accessService.require(userId, itemId, Access.VIEWER);
        return draftRepository.findByItemIdAndStatus(itemId, DraftStatus.OPEN)
                .map(DraftResponse::from)
                .orElseThrow(() -> new NotFoundException("No open draft for this file"));
    }

    @Transactional
    public DraftResponse save(Long userId, Long draftId, SaveDraftRequest request) {
        DraftEntity draft = openDraft(userId, draftId);
        if (draft.getLockVersion() != request.lockVersion()) {
            throw new ConflictException("Someone else saved this draft since you loaded it (now at "
                    + draft.getLockVersion() + "). Reload it, then save again");
        }
        draft.setContent(request.content());
        // @Version: if another save commits between our check and here, Hibernate refuses ours (409 as well)
        draftRepository.flush();
        return DraftResponse.from(draft);
    }

    @Transactional
    public DraftResponse publish(Long userId, Long draftId, PublishDraftRequest request) {
        DraftEntity draft = openDraft(userId, draftId);
        ItemEntity item = draft.getItem();

        // someone uploaded a new version while we were drafting: publishing would silently erase it
        Long baseId = draft.getBaseVersion() == null ? null : draft.getBaseVersion().getId();
        if (!Objects.equals(baseId, item.getCurrentVersion().getId())) {
            throw new ConflictException("The file got a new version since this draft started: discard the draft and start again");
        }

        byte[] bytes = draft.getContent() == null ? new byte[0] : draft.getContent().getBytes(StandardCharsets.UTF_8);
        String mimeType = isText(item.getCurrentVersion().getStoredObject())
                ? item.getCurrentVersion().getStoredObject().getMimeType() : "text/plain";
        fileService.reserveQuota(item.getOwner().getId(), bytes.length);
        StoredObjectEntity stored = storedObjectService.store(new ByteArrayInputStream(bytes), mimeType);
        FileVersionEntity version = fileService.createVersion(item, stored, userId,
                request == null ? null : request.changeNote());

        draft.setStatus(DraftStatus.PUBLISHED);
        draft.setPublishedVersion(version);
        draftRepository.flush();

        ActivityEventEntity event = activityService.record(userId, item, ActivityType.DRAFT_PUBLISHED,
                Map.of("draftId", draftId, "versionNumber", version.getVersionNumber()));
        activityService.notify(event, java.util.List.of(item.getOwner().getId(), draft.getStartedBy().getId()));
        extractionService.scheduleIfSupported(stored, userId);
        return DraftResponse.from(draft);
    }

    @Transactional
    public void discard(Long userId, Long draftId) {
        DraftEntity draft = openDraft(userId, draftId);
        draft.setStatus(DraftStatus.DISCARDED);
        ActivityEventEntity event = activityService.record(userId, draft.getItem(), ActivityType.DRAFT_DISCARDED,
                Map.of("draftId", draftId));
        activityService.notify(event, java.util.List.of(draft.getItem().getOwner().getId(), draft.getStartedBy().getId()));
    }

    private DraftEntity openDraft(Long userId, Long draftId) {
        DraftEntity draft = draftRepository.findById(draftId)
                .orElseThrow(() -> new NotFoundException("Draft not found"));
        accessService.require(userId, draft.getItem(), Access.EDITOR);
        if (draft.getStatus() != DraftStatus.OPEN) {
            throw new ConflictException("This draft is already " + draft.getStatus());
        }
        return draft;
    }

    // a text file starts the draft with its content; anything else (a PDF...) starts empty
    private String textOf(StoredObjectEntity object) {
        if (!isText(object) || object.getSizeBytes() > MAX_TEXT_BYTES) {
            return "";
        }
        try (InputStream in = storedObjectService.open(object)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\u0000", "");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static boolean isText(StoredObjectEntity object) {
        String type = object.getMimeType();
        return type.startsWith("text/") || type.equals("application/json") || type.equals("application/xml");
    }
}
