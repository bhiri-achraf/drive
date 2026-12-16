package com.drive.drive.version;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface FileVersionRepository extends JpaRepository<FileVersionEntity, Long> {

    // 0 when the file has no version yet, so the first one is 1
    @Query("select coalesce(max(v.versionNumber), 0) from FileVersionEntity v where v.item.id = :itemId")
    int maxVersionNumber(Long itemId);

    Page<FileVersionEntity> findByItemId(Long itemId, Pageable pageable);

    // the version must belong to THIS item: /items/5/versions/99 can't reach a version of another file
    Optional<FileVersionEntity> findByIdAndItemId(Long id, Long itemId);
}
