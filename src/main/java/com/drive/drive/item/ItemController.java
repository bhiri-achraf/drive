package com.drive.drive.item;

import com.drive.drive.common.web.PageResponse;
import com.drive.drive.security.CurrentUserId;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ItemController {

    private final ItemService itemService;

    @PostMapping("/folders")
    @ResponseStatus(HttpStatus.CREATED)
    public ItemResponse createFolder(@CurrentUserId Long userId, @Valid @RequestBody FolderRequest request) {
        return itemService.createFolder(userId, request);
    }

    // no parentId = the root of my drive
    @GetMapping("/items")
    public PageResponse<ItemResponse> list(@CurrentUserId Long userId,
                                           @RequestParam(required = false) Long parentId,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size,
                                           @RequestParam(required = false) String sort) {
        return itemService.list(userId, parentId, page, size, sort);
    }

    @GetMapping("/items/{id}")
    public ItemDetailResponse findById(@CurrentUserId Long userId, @PathVariable Long id) {
        return itemService.findById(userId, id);
    }

    // PATCH: we change one part of the item, its name
    @PatchMapping("/items/{id}")
    public ItemResponse rename(@CurrentUserId Long userId, @PathVariable Long id,
                               @Valid @RequestBody RenameRequest request) {
        return itemService.rename(userId, id, request);
    }

    @PostMapping("/items/{id}/move")
    public ItemResponse move(@CurrentUserId Long userId, @PathVariable Long id,
                             @Valid @RequestBody MoveRequest request) {
        return itemService.move(userId, id, request);
    }
}
