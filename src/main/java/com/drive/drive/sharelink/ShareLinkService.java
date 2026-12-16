package com.drive.drive.sharelink;

import com.drive.drive.activity.ActivityService;
import com.drive.drive.activity.ActivityType;
import com.drive.drive.common.exception.NotFoundException;
import com.drive.drive.common.exception.UnauthorizedException;
import com.drive.drive.common.security.Tokens;
import com.drive.drive.common.web.PageResponse;
import com.drive.drive.common.web.Paging;
import com.drive.drive.item.ItemEntity;
import com.drive.drive.item.ItemRepository;
import com.drive.drive.item.ItemResponse;
import com.drive.drive.item.ItemService;
import com.drive.drive.permission.Access;
import com.drive.drive.permission.AccessRole;
import com.drive.drive.permission.AccessService;
import com.drive.drive.user.UserRepository;
import com.drive.drive.version.DownloadedFile;
import com.drive.drive.version.FileService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * "Anyone with the link can view". The link's token is the key: like a password, only its hash is stored.
 * A link to a folder opens everything inside it, and nothing outside it.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShareLinkService {

    private static final Sort FOLDERS_FIRST = Sort.by(Sort.Direction.DESC, "type").and(Sort.by("name"));

    private final ShareLinkRepository linkRepository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final AccessService accessService;
    private final ActivityService activityService;
    private final FileService fileService;
    private final PasswordEncoder passwordEncoder;

    // ---- the owner manages the links ----

    @Transactional
    public ShareLinkResponse create(Long userId, Long itemId, ShareLinkRequest request) {
        ItemEntity item = accessService.require(userId, itemId, Access.OWNER);
        String token = Tokens.newToken();

        ShareLinkEntity link = new ShareLinkEntity();
        link.setItem(item);
        link.setTokenHash(Tokens.sha256(token));
        link.setRole(AccessRole.VIEWER); // a link without an account can only read
        link.setPasswordHash(request.password() == null ? null : passwordEncoder.encode(request.password()));
        link.setExpiresAt(request.expiresAt());
        link.setCreatedBy(userRepository.getReferenceById(userId));
        linkRepository.save(link);

        activityService.record(userId, item, ActivityType.LINK_CREATED, Map.of("linkId", link.getId()));
        return ShareLinkResponse.from(link, token);
    }

    public List<ShareLinkResponse> list(Long userId, Long itemId) {
        accessService.require(userId, itemId, Access.OWNER);
        return linkRepository.findByItemIdOrderByCreatedAtDesc(itemId).stream()
                .map(l -> ShareLinkResponse.from(l, null)).toList();
    }

    @Transactional
    public void revoke(Long userId, Long itemId, Long linkId) {
        ItemEntity item = accessService.require(userId, itemId, Access.OWNER);
        ShareLinkEntity link = linkRepository.findByIdAndItemId(linkId, itemId)
                .orElseThrow(() -> new NotFoundException("Link not found"));
        if (link.getRevokedAt() == null) {
            link.setRevokedAt(Instant.now());
            activityService.record(userId, item, ActivityType.LINK_REVOKED, Map.of("linkId", linkId));
        }
    }

    // ---- anyone with the link (no account) ----

    public ItemResponse open(String token, String password) {
        return ItemResponse.from(validLink(token, password).getItem());
    }

    // the content of the shared folder, or of a folder inside it
    public PageResponse<ItemResponse> list(String token, String password, Long folderId, int page, int size) {
        ShareLinkEntity link = validLink(token, password);
        ItemEntity folder = ItemService.requireFolder(folderId == null ? link.getItem() : inside(link, folderId));
        return PageResponse.from(itemRepository
                .findByParentIdAndTrashedAtIsNull(folder.getId(), Paging.of(page, size, null, Map.of(), FOLDERS_FIRST))
                .map(ItemResponse::from));
    }

    // the shared file, or a file inside the shared folder
    public DownloadedFile download(String token, String password, Long fileId) {
        ShareLinkEntity link = validLink(token, password);
        ItemEntity file = ItemService.requireFile(fileId == null ? link.getItem() : inside(link, fileId));
        return fileService.open(file, file.getCurrentVersion());
    }

    // revoked, expired, unknown or trashed: all the same 404, a guesser learns nothing
    private ShareLinkEntity validLink(String token, String password) {
        ShareLinkEntity link = linkRepository.findByTokenHash(Tokens.sha256(token))
                .filter(l -> l.getRevokedAt() == null)
                .filter(l -> l.getExpiresAt() == null || l.getExpiresAt().isAfter(Instant.now()))
                .filter(l -> !accessService.isInTrash(l.getItem()))
                .orElseThrow(() -> new NotFoundException("Link not found"));
        if (link.getPasswordHash() != null
                && (password == null || !passwordEncoder.matches(password, link.getPasswordHash()))) {
            throw new UnauthorizedException("This link needs a password (header X-Link-Password)");
        }
        return link;
    }

    // walk up from the item: it must reach the shared item without crossing the trash
    private ItemEntity inside(ShareLinkEntity link, Long itemId) {
        ItemEntity item = itemRepository.findById(itemId)
                .orElseThrow(() -> new NotFoundException("Item not found"));
        for (ItemEntity i = item; i != null; i = i.getParent()) {
            if (i.getTrashedAt() != null) {
                break;
            }
            if (i.getId().equals(link.getItem().getId())) {
                return item;
            }
        }
        throw new NotFoundException("Item not found");
    }
}
