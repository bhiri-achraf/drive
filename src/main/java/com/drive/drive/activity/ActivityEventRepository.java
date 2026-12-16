package com.drive.drive.activity;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ActivityEventRepository extends JpaRepository<ActivityEventEntity, Long> {

    Page<ActivityEventEntity> findByItemId(Long itemId, Pageable pageable);

    // "what others are doing": events by other people on items I own or that were shared with me directly
    @Query("""
            select e from ActivityEventEntity e join e.item i
            where (e.actor is null or e.actor.id <> :userId)
              and (i.owner.id = :userId
                   or exists (select p from ItemPermissionEntity p where p.item = i and p.user.id = :userId))""")
    Page<ActivityEventEntity> findFeed(Long userId, Pageable pageable);
}
