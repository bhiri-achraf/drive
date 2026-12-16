package com.drive.drive.permission;

import com.drive.drive.item.ItemEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ItemPermissionRepository extends JpaRepository<ItemPermissionEntity, Long> {

    // this user's still-valid permissions on any of these items (an item and its parents): one query for the whole chain
    @Query("""
            select p from ItemPermissionEntity p
            where p.user.id = :userId and p.item.id in :itemIds
              and (p.expiresAt is null or p.expiresAt > :now)""")
    List<ItemPermissionEntity> findValid(Long userId, Collection<Long> itemIds, Instant now);

    Optional<ItemPermissionEntity> findByItemIdAndUserId(Long itemId, Long userId);

    boolean existsByItemIdAndUserId(Long itemId, Long userId);

    List<ItemPermissionEntity> findByItemIdOrderByCreatedAt(Long itemId);

    // "Shared with me": items given to me directly, not in the trash
    @Query(value = """
            select p.item from ItemPermissionEntity p
            where p.user.id = :userId and p.item.trashedAt is null
              and (p.expiresAt is null or p.expiresAt > :now)""",
            countQuery = """
            select count(p) from ItemPermissionEntity p
            where p.user.id = :userId and p.item.trashedAt is null
              and (p.expiresAt is null or p.expiresAt > :now)""")
    Page<ItemEntity> findSharedWith(Long userId, Instant now, Pageable pageable);
}
