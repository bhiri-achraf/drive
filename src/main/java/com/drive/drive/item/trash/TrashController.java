package com.drive.drive.item.trash;

import com.drive.drive.common.web.PageResponse;
import com.drive.drive.item.ItemResponse;
import com.drive.drive.security.CurrentUserId;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TrashController {

    private final TrashService trashService;

    @PostMapping("/items/{id}/trash")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void trash(@CurrentUserId Long userId, @PathVariable Long id) {
        trashService.trash(userId, id);
    }

    @GetMapping("/trash")
    public PageResponse<ItemResponse> list(@CurrentUserId Long userId,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return trashService.list(userId, page, size);
    }

    @PostMapping("/items/{id}/restore")
    public ItemResponse restore(@CurrentUserId Long userId, @PathVariable Long id) {
        return trashService.restore(userId, id);
    }

    // forever: only for an item already in the trash
    @DeleteMapping("/items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteForever(@CurrentUserId Long userId, @PathVariable Long id) {
        trashService.deleteForever(userId, id);
    }

    @DeleteMapping("/trash")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void empty(@CurrentUserId Long userId) {
        trashService.empty(userId);
    }
}
