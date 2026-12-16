package com.drive.drive.item;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

// findById, save, getReferenceById... already come from JpaRepository
public interface ItemRepository extends JpaRepository<ItemEntity, Long> {

    // ---- names: is it free? (case ignored, trash excluded) ----

    // the item with this name in a folder, or at the root of My Drive (used by the demo seeder)
    Optional<ItemEntity> findByParentIdAndNameIgnoreCaseAndTrashedAtIsNull(Long parentId, String name);

    Optional<ItemEntity> findByOwnerIdAndParentIsNullAndNameIgnoreCaseAndTrashedAtIsNull(Long ownerId, String name);

    // same name inside a folder?
    boolean existsByParentIdAndNameIgnoreCaseAndTrashedAtIsNull(Long parentId, String name);

    // same name at the root of this user's drive? (no parent, so we compare the owner)
    boolean existsByOwnerIdAndParentIsNullAndNameIgnoreCaseAndTrashedAtIsNull(Long ownerId, String name);

    // ---- listings ----

    Page<ItemEntity> findByParentIdAndTrashedAtIsNull(Long parentId, Pageable pageable);

    Page<ItemEntity> findByOwnerIdAndParentIsNullAndTrashedAtIsNull(Long ownerId, Pageable pageable);

    // the trash shows only what was trashed itself: the content of a trashed folder goes with it
    Page<ItemEntity> findByOwnerIdAndTrashedAtIsNotNull(Long ownerId, Pageable pageable);

    List<ItemEntity> findByOwnerIdAndTrashedAtIsNotNull(Long ownerId);

    // ---- a whole tree (an item and everything inside it), for "delete forever" ----

    // every id of the tree, found by SQL itself: one query, whatever the depth
    String TREE = """
            WITH RECURSIVE tree AS (
                SELECT id FROM item WHERE id = :itemId
                UNION ALL
                SELECT c.id FROM item c JOIN tree t ON c.parent_id = t.id)
            """;

    // the bytes this tree counts in the owner's quota
    @Query(value = TREE + """
            SELECT COALESCE(SUM(o.size_bytes), 0) FROM file_version v
            JOIN stored_object o ON o.id = v.stored_object_id
            WHERE v.item_id IN (SELECT id FROM tree)""", nativeQuery = true)
    long sumVersionBytes(Long itemId);

    // the stored files this tree uses: after the delete, the ones nobody else uses can go
    @Query(value = TREE + """
            SELECT v.stored_object_id FROM file_version v WHERE v.item_id IN (SELECT id FROM tree)
            UNION
            SELECT d.stored_object_id FROM draft d
            WHERE d.item_id IN (SELECT id FROM tree) AND d.stored_object_id IS NOT NULL""", nativeQuery = true)
    List<Long> storedObjectIdsInTree(Long itemId);

    // item -> current version -> item is a circle of foreign keys: cut it before deleting
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = TREE + "UPDATE item SET current_version_id = NULL WHERE id IN (SELECT id FROM tree)",
            nativeQuery = true)
    void clearCurrentVersionsInTree(Long itemId);

    // the database deletes the children, versions, comments, permissions... (ON DELETE CASCADE)
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "DELETE FROM item WHERE id = :itemId", nativeQuery = true)
    void deleteTree(Long itemId);

    // ---- search: by name, or by the text found inside the file ----

    String SEARCH_WHERE = """
            FROM item i
            WHERE i.trashed_at IS NULL
              AND (i.owner_id = :userId OR EXISTS (
                    SELECT 1 FROM item_permission p WHERE p.item_id = i.id AND p.user_id = :userId
                      AND (p.expires_at IS NULL OR p.expires_at > now())))
              AND (lower(i.name) LIKE :namePattern ESCAPE '\\'
                   OR EXISTS (
                    SELECT 1 FROM file_version v
                    JOIN extraction_job j ON j.stored_object_id = v.stored_object_id AND j.status = 'SUCCEEDED'
                    JOIN extracted_page pg ON pg.extraction_job_id = j.id
                    WHERE v.id = i.current_version_id
                      AND to_tsvector('simple', pg.content) @@ plainto_tsquery('simple', :text)))
            """;

    @Query(value = "SELECT i.* " + SEARCH_WHERE + " ORDER BY i.updated_at DESC NULLS LAST, i.id DESC",
            countQuery = "SELECT count(*) " + SEARCH_WHERE,
            nativeQuery = true)
    Page<ItemEntity> search(Long userId, String namePattern, String text, Pageable pageable);
}
