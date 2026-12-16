package com.drive.drive.extraction;

import com.drive.drive.storage.StorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Takes one PENDING job at a time and reads the file. Three short transactions, so the slow part
 * (reading a 300-page PDF) never holds a database connection or a lock:
 * 1. claim: PENDING -> RUNNING          (transaction)
 * 2. read the file                      (no transaction)
 * 3. save the pages, SUCCEEDED / retry  (transaction)
 */
@Slf4j
@Component
public class ExtractionWorker {

    private static final int MAX_ATTEMPTS = 3;

    private final ExtractionJobRepository jobRepository;
    private final ExtractedPageRepository pageRepository;
    private final StorageService storageService;
    private final TransactionTemplate transaction;
    private final Map<ExtractionEngine, TextExtractor> extractors;

    public ExtractionWorker(ExtractionJobRepository jobRepository, ExtractedPageRepository pageRepository,
                            StorageService storageService, TransactionTemplate transaction,
                            List<TextExtractor> extractors) {
        this.jobRepository = jobRepository;
        this.pageRepository = pageRepository;
        this.storageService = storageService;
        this.transaction = transaction;
        // Spring gives every TextExtractor bean: index them by engine
        this.extractors = extractors.stream().collect(Collectors.toMap(TextExtractor::engine, Function.identity()));
    }

    @Scheduled(fixedDelayString = "${app.extraction.poll-ms}")
    public void runPending() {
        // empty the queue, one job at a time
        Claimed job;
        while ((job = claim()) != null) {
            process(job);
        }
    }

    // what the worker needs once the transaction is closed (entities would be detached)
    private record Claimed(Long id, ExtractionEngine engine, String language, String storageKey, int attempts) {
    }

    private Claimed claim() {
        return transaction.execute(status -> jobRepository.claimNext().map(job -> {
            job.setStatus(ExtractionStatus.RUNNING);
            job.setStartedAt(Instant.now());
            job.setAttempts(job.getAttempts() + 1);
            return new Claimed(job.getId(), job.getEngine(), job.getLanguage(),
                    job.getStoredObject().getStorageKey(), job.getAttempts());
        }).orElse(null));
    }

    private void process(Claimed job) {
        List<TextExtractor.PageText> pages;
        try {
            TextExtractor extractor = extractors.get(job.engine());
            if (extractor == null) {
                throw new IllegalStateException("No extractor for " + job.engine());
            }
            try (InputStream in = storageService.open(job.storageKey())) {
                pages = extractor.extract(in, job.language());
            }
        } catch (Exception e) {
            log.warn("Extraction job {} failed (attempt {}): {}", job.id(), job.attempts(), e.getMessage());
            fail(job, e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
            return;
        }
        succeed(job, pages);
    }

    private void succeed(Claimed claimed, List<TextExtractor.PageText> pages) {
        transaction.executeWithoutResult(status -> {
            ExtractionJobEntity job = jobRepository.findById(claimed.id()).orElseThrow();
            for (TextExtractor.PageText p : pages) {
                ExtractedPageEntity page = new ExtractedPageEntity();
                page.setExtractionJob(job);
                page.setPageNumber(p.pageNumber());
                // PostgreSQL text can't hold the \0 character that some PDFs contain
                page.setContent(p.content().replace("\u0000", ""));
                page.setConfidence(p.confidence());
                pageRepository.save(page);
            }
            job.setStatus(ExtractionStatus.SUCCEEDED);
            job.setPageCount(pages.size());
            job.setErrorMessage(null);
            job.setFinishedAt(Instant.now());
        });
    }

    // a failure goes back in the queue, up to 3 attempts
    private void fail(Claimed claimed, String message) {
        transaction.executeWithoutResult(status -> {
            ExtractionJobEntity job = jobRepository.findById(claimed.id()).orElseThrow();
            boolean retry = claimed.attempts() < MAX_ATTEMPTS && !message.contains("not installed");
            job.setStatus(retry ? ExtractionStatus.PENDING : ExtractionStatus.FAILED);
            job.setErrorMessage(message.length() > 2000 ? message.substring(0, 2000) : message);
            job.setFinishedAt(retry ? null : Instant.now());
        });
    }
}
