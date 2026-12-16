package com.drive.drive.item.state;

import com.drive.drive.item.ItemEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UserItemStateRepository extends JpaRepository<UserItemStateEntity, UserItemStateId> {

    @Query(value = """
            select s.item from UserItemStateEntity s
            where s.user.id = :userId and s.starredAt is not null and s.item.trashedAt is null""",
            countQuery = """
            select count(s) from UserItemStateEntity s
            where s.user.id = :userId and s.starredAt is not null and s.item.trashedAt is null""")
    Page<ItemEntity> findStarred(Long userId, Pageable pageable);

    @Query(value = """
            select s.item from UserItemStateEntity s
            where s.user.id = :userId and s.lastOpenedAt is not null and s.item.trashedAt is null""",
            countQuery = """
            select count(s) from UserItemStateEntity s
            where s.user.id = :userId and s.lastOpenedAt is not null and s.item.trashedAt is null""")
    Page<ItemEntity> findRecent(Long userId, Pageable pageable);
}
