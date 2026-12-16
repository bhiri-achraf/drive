package com.drive.drive.search;

import com.drive.drive.common.exception.BadRequestException;
import com.drive.drive.common.web.PageResponse;
import com.drive.drive.item.ItemEntity;
import com.drive.drive.item.ItemRepository;
import com.drive.drive.item.ItemResponse;
import com.drive.drive.permission.Access;
import com.drive.drive.permission.AccessService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

// one search box for names AND the text inside PDFs and images (from text extraction)
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SearchService {

    private final ItemRepository itemRepository;
    private final AccessService accessService;

    public PageResponse<ItemResponse> search(Long userId, String query, int page, int size) {
        String q = query == null ? "" : query.trim();
        if (q.length() < 2 || q.length() > 200) {
            throw new BadRequestException("Search between 2 and 200 characters");
        }
        // % and _ are wildcards in LIKE: escape them, so "100%" searches for "100%"
        String escaped = q.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");

        Page<ItemEntity> items = itemRepository.search(userId, "%" + escaped + "%", q,
                PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 100)));
        // the SQL checks owner and direct shares; this also hides items inside a trashed folder
        var visible = items.getContent().stream()
                .filter(i -> accessService.accessOf(userId, i) != Access.NONE)
                .map(ItemResponse::from).toList();
        return PageResponse.from(new PageImpl<>(visible, items.getPageable(), items.getTotalElements()));
    }
}
