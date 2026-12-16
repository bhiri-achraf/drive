package com.drive.drive.item;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

// findById, save, getReferenceById... already come from JpaRepository
public interface ItemRepository extends JpaRepository<ItemEntity, Long> {

    // same name inside a folder? (case ignored, trash excluded)
    boolean existsByParentIdAndNameIgnoreCaseAndTrashedAtIsNull(Long parentId, String name);
    Page<ItemEntity> findByParentIdAndTrashedAtIsNull(Long parentId, Pageable pageable);
    Page<ItemEntity> findByOwnerIdAndParentIsNullAndTrashedAtIsNull(Long ownerId, Pageable pageable);

    // same name at the root of this user's drive? (no parent, so we compare the owner)
    boolean existsByOwnerIdAndParentIsNullAndNameIgnoreCaseAndTrashedAtIsNull(Long ownerId, String name);
}
