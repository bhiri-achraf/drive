package com.drive.drive.common.web;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Map;

// turns ?page=0&size=10&sort=name,asc into a Pageable
public final class Paging {

    public static final int MAX_SIZE = 100;

    private Paging() {
    }

    /**
     * sortable maps the name the front sends to the entity field: any other name uses defaultSort,
     * so a client can never sort on a field we did not choose.
     */
    public static Pageable of(int page, int size, String sort, Map<String, String> sortable, Sort defaultSort) {
        Sort order = defaultSort;
        if (sort != null && !sort.isBlank()) {
            String[] parts = sort.split(",");
            String field = sortable.get(parts[0].trim());
            if (field != null) {
                boolean desc = parts.length > 1 && parts[1].trim().equalsIgnoreCase("desc");
                order = Sort.by(desc ? Sort.Direction.DESC : Sort.Direction.ASC, field);
            }
        }
        // id last: rows with the same value keep the same order from one page to the next
        return PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_SIZE), order.and(Sort.by("id")));
    }
}
