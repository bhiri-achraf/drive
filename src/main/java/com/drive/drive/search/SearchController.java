package com.drive.drive.search;

import com.drive.drive.common.web.PageResponse;
import com.drive.drive.item.ItemResponse;
import com.drive.drive.security.CurrentUserId;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    @GetMapping("/api/search")
    public PageResponse<ItemResponse> search(@CurrentUserId Long userId, @RequestParam String q,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return searchService.search(userId, q, page, size);
    }
}
