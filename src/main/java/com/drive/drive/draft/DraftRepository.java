package com.drive.drive.draft;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DraftRepository extends JpaRepository<DraftEntity, Long> {

    // at most one OPEN draft per file (unique index uq_draft_open_per_item)
    Optional<DraftEntity> findByItemIdAndStatus(Long itemId, DraftStatus status);
}
