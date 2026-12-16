package com.drive.drive.item.state;

import com.drive.drive.common.web.PageResponse;
import com.drive.drive.common.web.Paging;
import com.drive.drive.item.ItemEntity;
import com.drive.drive.item.ItemResponse;
import com.drive.drive.permission.Access;
import com.drive.drive.permission.AccessService;
import com.drive.drive.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

// per-user marks on an item: starred, and when I last opened it (one row per user and item)
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ItemStateService {

    private final UserItemStateRepository stateRepository;
    private final UserRepository userRepository;
    private final AccessService accessService;

    @Transactional
    public void star(Long userId, Long itemId) {
        ItemEntity item = accessService.require(userId, itemId, Access.VIEWER);
        UserItemStateEntity state = getOrCreate(userId, item);
        if (state.getStarredAt() == null) {
            state.setStarredAt(Instant.now());
        }
    }

    @Transactional
    public void unstar(Long userId, Long itemId) {
        ItemEntity item = accessService.require(userId, itemId, Access.VIEWER);
        stateRepository.findById(new UserItemStateId(userId, item.getId()))
                .ifPresent(s -> s.setStarredAt(null));
    }

    @Transactional
    public void touchOpened(Long userId, ItemEntity item) {
        getOrCreate(userId, item).setLastOpenedAt(Instant.now());
    }

    public PageResponse<ItemResponse> starred(Long userId, int page, int size) {
        return visibleOnly(userId, stateRepository.findStarred(userId,
                Paging.of(page, size, null, Map.of(), Sort.by(Sort.Direction.DESC, "starredAt"))));
    }

    public PageResponse<ItemResponse> recent(Long userId, int page, int size) {
        return visibleOnly(userId, stateRepository.findRecent(userId,
                Paging.of(page, size, null, Map.of(), Sort.by(Sort.Direction.DESC, "lastOpenedAt"))));
    }

    // a star stays when access is removed or a parent folder is trashed: hide those rows
    private PageResponse<ItemResponse> visibleOnly(Long userId, Page<ItemEntity> page) {
        var visible = page.getContent().stream()
                .filter(i -> accessService.accessOf(userId, i) != Access.NONE)
                .map(ItemResponse::from)
                .toList();
        return PageResponse.from(new PageImpl<>(visible, page.getPageable(), page.getTotalElements()));
    }

    private UserItemStateEntity getOrCreate(Long userId, ItemEntity item) {
        UserItemStateId id = new UserItemStateId(userId, item.getId());
        return stateRepository.findById(id).orElseGet(() -> {
            UserItemStateEntity state = new UserItemStateEntity();
            state.setId(id);
            state.setUser(userRepository.getReferenceById(userId));
            state.setItem(item);
            return stateRepository.save(state);
        });
    }
}
