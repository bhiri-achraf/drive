package com.drive.drive.storage;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StoredObjectRepository extends JpaRepository<StoredObjectEntity, Long> {

    Optional<StoredObjectEntity> findByChecksumSha256(String checksumSha256);

    // among these, the ones no version and no draft uses anymore
    @Query(value = """
            SELECT * FROM stored_object s
            WHERE s.id IN (:ids)
              AND NOT EXISTS (SELECT 1 FROM file_version v WHERE v.stored_object_id = s.id)
              AND NOT EXISTS (SELECT 1 FROM draft d WHERE d.stored_object_id = s.id)""", nativeQuery = true)
    List<StoredObjectEntity> findUnused(Collection<Long> ids);

    // native: the entity is @Immutable, and its extraction jobs go with it (ON DELETE CASCADE)
    @Modifying(flushAutomatically = true)
    @Query(value = "DELETE FROM stored_object WHERE id IN (:ids)", nativeQuery = true)
    void deleteByIds(Collection<Long> ids);
}
