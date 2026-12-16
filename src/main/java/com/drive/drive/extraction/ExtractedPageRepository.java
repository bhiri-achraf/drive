package com.drive.drive.extraction;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExtractedPageRepository extends JpaRepository<ExtractedPageEntity, Long> {

    List<ExtractedPageEntity> findByExtractionJobIdOrderByPageNumber(Long extractionJobId);
}
