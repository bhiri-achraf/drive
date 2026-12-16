package com.drive.drive.common.web;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PagingTest {

    private static final Map<String, String> SORTABLE = Map.of("name", "name", "updatedAt", "updatedAt");
    private static final Sort DEFAULT = Sort.by("type");

    @Test
    void readsFieldAndDirection_andAddsIdLast() {
        Pageable p = Paging.of(2, 10, "updatedAt,desc", SORTABLE, DEFAULT);

        assertThat(p.getPageNumber()).isEqualTo(2);
        assertThat(p.getPageSize()).isEqualTo(10);
        assertThat(p.getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "updatedAt").and(Sort.by("id")));
    }

    @Test
    void unknownField_fallsBackToDefaultSort() {
        // a client must never sort on a column we didn't choose (e.g. the owner's password hash)
        Pageable p = Paging.of(0, 10, "passwordHash,asc", SORTABLE, DEFAULT);

        assertThat(p.getSort()).isEqualTo(DEFAULT.and(Sort.by("id")));
    }

    @Test
    void noDirection_meansAscending() {
        assertThat(Paging.of(0, 10, "name", SORTABLE, DEFAULT).getSort().getOrderFor("name").getDirection())
                .isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void clampsPageAndSize() {
        Pageable tooBig = Paging.of(-3, 10_000, null, SORTABLE, DEFAULT);
        Pageable tooSmall = Paging.of(0, 0, "", SORTABLE, DEFAULT);

        assertThat(tooBig.getPageNumber()).isZero();
        assertThat(tooBig.getPageSize()).isEqualTo(Paging.MAX_SIZE);
        assertThat(tooSmall.getPageSize()).isEqualTo(1);
    }
}
