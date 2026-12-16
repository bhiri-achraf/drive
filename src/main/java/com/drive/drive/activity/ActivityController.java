package com.drive.drive.activity;

import com.drive.drive.common.web.PageResponse;
import com.drive.drive.security.CurrentUserId;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ActivityController {

    private final ActivityService activityService;

    // the history of one item
    @GetMapping("/items/{id}/activity")
    public PageResponse<ActivityResponse> itemActivity(@CurrentUserId Long userId, @PathVariable Long id,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "20") int size) {
        return activityService.itemActivity(userId, id, page, size);
    }

    // what other people did on my items and on items shared with me
    @GetMapping("/activity")
    public PageResponse<ActivityResponse> feed(@CurrentUserId Long userId,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "20") int size) {
        return activityService.feed(userId, page, size);
    }
}
