package com.drive.drive.extraction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ExtractionResponse(
        Long jobId,
        ExtractionStatus status,
        ExtractionEngine engine,
        int attempts,
        Integer pageCount,
        String errorMessage,
        Instant createdAt,
        Instant finishedAt,
        List<Page> pages   // empty until SUCCEEDED
) {
    public record Page(int pageNumber, String content, BigDecimal confidence) {
        public static Page from(ExtractedPageEntity p) {
            return new Page(p.getPageNumber(), p.getContent(), p.getConfidence());
        }
    }

    public static ExtractionResponse from(ExtractionJobEntity job, List<ExtractedPageEntity> pages) {
        return new ExtractionResponse(job.getId(), job.getStatus(), job.getEngine(), job.getAttempts(),
                job.getPageCount(), job.getErrorMessage(), job.getCreatedAt(), job.getFinishedAt(),
                pages.stream().map(Page::from).toList());
    }
}
