package com.drive.drive.extraction;

import com.drive.drive.common.exception.BadRequestException;
import com.drive.drive.common.exception.ConflictException;
import com.drive.drive.common.exception.NotFoundException;
import com.drive.drive.item.ItemEntity;
import com.drive.drive.item.ItemService;
import com.drive.drive.permission.Access;
import com.drive.drive.permission.AccessService;
import com.drive.drive.storage.StoredObjectEntity;
import com.drive.drive.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Text extraction runs in the background: the upload only adds a PENDING job (fast),
 * and ExtractionWorker does the slow reading later. Jobs are per stored bytes, not per item:
 * the same PDF uploaded twice is read once.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExtractionService {

    private final ExtractionJobRepository jobRepository;
    private final ExtractedPageRepository pageRepository;
    private final UserRepository userRepository;
    private final AccessService accessService;

    // called after every upload: queue a job if we know how to read this type and nobody did yet
    @Transactional
    public void scheduleIfSupported(StoredObjectEntity object, Long userId) {
        ExtractionEngine engine = engineFor(object.getMimeType());
        if (engine != null && !jobRepository.existsByStoredObjectId(object.getId())) {
            newJob(object, userId, engine, null);
        }
    }

    // run it again: after a failure, or with another OCR language ("fra")
    @Transactional
    public ExtractionResponse requestAgain(Long userId, Long itemId, String language) {
        StoredObjectEntity object = currentObject(accessService.require(userId, itemId, Access.EDITOR));
        ExtractionEngine engine = engineFor(object.getMimeType());
        if (engine == null) {
            throw new BadRequestException("Text can only be extracted from PDFs and images");
        }
        if (jobRepository.existsByStoredObjectIdAndStatusIn(object.getId(),
                List.of(ExtractionStatus.PENDING, ExtractionStatus.RUNNING))) {
            throw new ConflictException("An extraction is already waiting or running for this file");
        }
        return ExtractionResponse.from(newJob(object, userId, engine, language), List.of());
    }

    // the text of the CURRENT version
    public ExtractionResponse textOf(Long userId, Long itemId) {
        StoredObjectEntity object = currentObject(accessService.require(userId, itemId, Access.VIEWER));
        ExtractionJobEntity job = jobRepository.findFirstByStoredObjectIdOrderByIdDesc(object.getId())
                .orElseThrow(() -> new NotFoundException("No text extraction for this file"));
        List<ExtractedPageEntity> pages = job.getStatus() == ExtractionStatus.SUCCEEDED
                ? pageRepository.findByExtractionJobIdOrderByPageNumber(job.getId())
                : List.of();
        return ExtractionResponse.from(job, pages);
    }

    static ExtractionEngine engineFor(String mimeType) {
        if (mimeType == null) {
            return null;
        }
        if (mimeType.equals("application/pdf")) {
            return ExtractionEngine.PDFBOX;
        }
        if (mimeType.startsWith("image/")) {
            return ExtractionEngine.TESSERACT;
        }
        return null;
    }

    private StoredObjectEntity currentObject(ItemEntity item) {
        ItemService.requireFile(item);
        return item.getCurrentVersion().getStoredObject();
    }

    private ExtractionJobEntity newJob(StoredObjectEntity object, Long userId, ExtractionEngine engine, String language) {
        ExtractionJobEntity job = new ExtractionJobEntity();
        job.setStoredObject(object);
        job.setRequestedBy(userId == null ? null : userRepository.getReferenceById(userId));
        job.setEngine(engine);
        job.setLanguage(language == null || language.isBlank() ? null : language.trim());
        return jobRepository.save(job);
    }
}
