package com.drive.drive.item;

import com.drive.drive.auth.CurrentUserId;
import com.drive.drive.common.web.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ItemStateController {

    private final ItemStateService itemStateService;

    // PUT and DELETE: starring twice changes nothing, so both are safe to repeat
    @PutMapping("/items/{id}/star")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void star(@CurrentUserId Long userId, @PathVariable Long id) {
        itemStateService.star(userId, id);
    }

    @DeleteMapping("/items/{id}/star")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unstar(@CurrentUserId Long userId, @PathVariable Long id) {
        itemStateService.unstar(userId, id);
    }

    @GetMapping("/starred")
    public PageResponse<ItemResponse> starred(@CurrentUserId Long userId,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "20") int size) {
        return itemStateService.starred(userId, page, size);
    }

    @GetMapping("/recent")
    public PageResponse<ItemResponse> recent(@CurrentUserId Long userId,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return itemStateService.recent(userId, page, size);
    }
}
