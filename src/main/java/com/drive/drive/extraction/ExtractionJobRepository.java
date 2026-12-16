package com.drive.drive.extraction;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.Optional;

public interface ExtractionJobRepository extends JpaRepository<ExtractionJobEntity, Long> {

    boolean existsByStoredObjectId(Long storedObjectId);

    boolean existsByStoredObjectIdAndStatusIn(Long storedObjectId, Collection<ExtractionStatus> statuses);

    // the latest attempt for these bytes
    Optional<ExtractionJobEntity> findFirstByStoredObjectIdOrderByIdDesc(Long storedObjectId);

    // the worker's queue: the oldest waiting job, or one stuck RUNNING for 10 minutes (the app crashed).
    // FOR UPDATE SKIP LOCKED: if two workers run, each takes a different job instead of waiting
    @Query(value = """
            SELECT * FROM extraction_job
            WHERE status = 'PENDING'
               OR (status = 'RUNNING' AND started_at < now() - interval '10 minutes')
            ORDER BY created_at, id
            LIMIT 1
            FOR UPDATE SKIP LOCKED""", nativeQuery = true)
    Optional<ExtractionJobEntity> claimNext();
}
